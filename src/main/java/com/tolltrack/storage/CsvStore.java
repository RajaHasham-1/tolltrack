package com.tolltrack.storage;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

public final class CsvStore {
    private final Path dir;
    private final Object lock = new Object();

    public CsvStore(Path dir) {
        this.dir = dir;
        try { Files.createDirectories(dir); } catch (IOException e) { throw new IllegalStateException("Cannot create data directory: " + dir, e); }
    }

    public Path dir() { return dir; }
    public Object lock() { return lock; }
    public Path file(String name) { return dir.resolve(name); }

    public List<String[]> read(String name, String[] header) {
        synchronized (lock) {
            Path f = file(name);
            if (!Files.exists(f)) {
                write(name, header, Collections.emptyList());
                return new ArrayList<>();
            }
            try (BufferedReader br = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                List<String[]> rows = new ArrayList<>();
                String line;
                boolean first = true;
                while ((line = br.readLine()) != null) {
                    if (line.isEmpty()) continue;
                    List<String> cols = parseLine(line);
                    if (first) { first = false; continue; } // header
                    rows.add(cols.toArray(new String[0]));
                }
                return rows;
            } catch (IOException e) {
                throw new StorageException("Could not read " + f.getFileName(), e);
            }
        }
    }

    public void write(String name, String[] header, List<String[]> rows) {
        synchronized (lock) {
            Path f = file(name);
            Path tmp = dir.resolve(name + ".tmp");
            try (BufferedWriter bw = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                bw.write(line(header));
                bw.newLine();
                for (String[] row : rows) {
                    bw.write(line(row));
                    bw.newLine();
                }
            } catch (IOException e) {
                throw new StorageException("Could not write " + f.getFileName(), e);
            }
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                try { Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING); }
                catch (IOException e2) { throw new StorageException("Could not save " + f.getFileName(), e2); }
            }
        }
    }

    public long nextId(String key) {
        synchronized (lock) {
            Map<String, Long> map = new LinkedHashMap<>();
            for (String[] row : read("counters.csv", new String[]{"key","value"})) {
                if (row.length >= 2) map.put(row[0], parseLong(row[1], 0));
            }
            long next = map.getOrDefault(key, 0L) + 1L;
            map.put(key, next);
            List<String[]> rows = new ArrayList<>();
            for (var e : map.entrySet()) rows.add(new String[]{e.getKey(), String.valueOf(e.getValue())});
            write("counters.csv", new String[]{"key","value"}, rows);
            return next;
        }
    }

    public static String line(String[] cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(cols[i]));
        }
        return sb.toString();
    }

    public static String escape(String value) {
        if (value == null) return "";
        boolean needs = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String v = value.replace("\"", "\"\"");
        return needs ? "\"" + v + "\"" : v;
    }

    public static List<String> parseLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else inQuotes = false;
                } else {
                    cur.append(ch);
                }
            } else {
                if (ch == ',') { out.add(cur.toString()); cur.setLength(0); }
                else if (ch == '"') inQuotes = true;
                else cur.append(ch);
            }
        }
        out.add(cur.toString());
        return out;
    }

    public static String get(String[] row, int i) { return i < row.length ? row[i] : ""; }
    public static long parseLong(String s, long def) { try { return s == null || s.isBlank() ? def : Long.parseLong(s.trim()); } catch (Exception e) { return def; } }
    public static int parseInt(String s, int def) { try { return s == null || s.isBlank() ? def : Integer.parseInt(s.trim()); } catch (Exception e) { return def; } }
    public static BigDecimal parseMoney(String s) { try { return s == null || s.isBlank() ? new BigDecimal("0.00") : new BigDecimal(s.trim()); } catch (Exception e) { return new BigDecimal("0.00"); } }
    public static boolean parseBool(String s) { return "true".equalsIgnoreCase(s) || "1".equals(s) || "yes".equalsIgnoreCase(s); }
    public static LocalDateTime parseDateTime(String s) { return (s == null || s.isBlank()) ? null : LocalDateTime.parse(s.trim()); }
    public static String fmtDateTime(LocalDateTime dt) { return dt == null ? "" : dt.toString(); }
    public static String fmtMoney(BigDecimal v) { return v == null ? "0.00" : v.toPlainString(); }
}
