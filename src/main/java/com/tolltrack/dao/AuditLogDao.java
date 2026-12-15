package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.*;
import com.tolltrack.storage.CsvStore;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class AuditLogDao {
    private static final String FILE = "audit_logs.csv";
    private static final String[] HEADER = {"audit_id","actor_id","action","target_entity","details","occurred_at"};
    private static final String USERS_FILE = "users.csv";
    private static final String[] USERS_HEADER = {"user_id","username","password_hash","full_name","role","active"};
    private final CsvStore store; public AuditLogDao(ConnectionFactory c){this.store=c.store();}

    public List<AuditEntry> search(AuditFilter f) {
        synchronized (store.lock()) {
            Map<Long,String[]> users = new HashMap<>();
            for (String[] u : store.read(USERS_FILE, USERS_HEADER)) users.put(CsvStore.parseLong(u[0],-1), u);
            List<AuditEntry> out = new ArrayList<>();
            for (String[] r : store.read(FILE, HEADER)) {
                LocalDateTime at = CsvStore.parseDateTime(CsvStore.get(r,5));
                Long actorId = CsvStore.get(r,1).isBlank() ? null : CsvStore.parseLong(r[1], -1);
                if (f.from()!=null && at.toLocalDate().isBefore(f.from())) continue;
                if (f.through()!=null && at.toLocalDate().isAfter(f.through())) continue;
                if (f.actorId()!=null && !Objects.equals(actorId, f.actorId())) continue;
                if (f.action()!=null && !f.action().isBlank() && !f.action().equals(CsvStore.get(r,2))) continue;
                String actorName = actorId == null ? null : (users.get(actorId)==null?null:users.get(actorId)[3]);
                out.add(new AuditEntry(CsvStore.parseLong(r[0],0), at, actorId, actorName, CsvStore.get(r,2), CsvStore.get(r,3), CsvStore.get(r,4)));
            }
            out.sort(Comparator.comparing(AuditEntry::occurredAt).reversed().thenComparing(Comparator.comparing(AuditEntry::auditId).reversed()));
            if (out.size() > 1000) return List.copyOf(out.subList(0,1000));
            return List.copyOf(out);
        }
    }
    public List<String> actions() {
        synchronized (store.lock()) {
            Set<String> set = new TreeSet<>();
            for (String[] r : store.read(FILE, HEADER)) { String a = CsvStore.get(r,2); if (!a.isBlank()) set.add(a); }
            return List.copyOf(set);
        }
    }
    public List<OperatorOption> actors() {
        synchronized (store.lock()) {
            Set<Long> ids = new LinkedHashSet<>();
            for (String[] r : store.read(FILE, HEADER)) if (!CsvStore.get(r,1).isBlank()) ids.add(CsvStore.parseLong(r[1],-1));
            Map<Long,String[]> users = new HashMap<>();
            for (String[] u : store.read(USERS_FILE, USERS_HEADER)) users.put(CsvStore.parseLong(u[0],-1), u);
            List<OperatorOption> out = new ArrayList<>();
            for (Long id : ids) { String[] u = users.get(id); if (u!=null) out.add(new OperatorOption(id, u[3])); }
            out.sort(Comparator.comparing(OperatorOption::fullName, String.CASE_INSENSITIVE_ORDER));
            return List.copyOf(out);
        }
    }
    public void record(Long actor,String action,String target,String details) {
        synchronized (store.lock()) {
            List<String[]> rows = store.read(FILE, HEADER);
            long id = store.nextId("audit_id");
            rows.add(new String[]{String.valueOf(id), actor==null?"":String.valueOf(actor), action, target, details, LocalDateTime.now().toString()});
            store.write(FILE, HEADER, rows);
        }
    }
}
