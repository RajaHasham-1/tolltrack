package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.*;
import com.tolltrack.storage.CsvStore;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class ReportDao {
    private final CsvStore store;
    private final TransactionDao txDao;
    public ReportDao(ConnectionFactory connections) { this.store = connections.store(); this.txDao = new TransactionDao(connections); }

    public DashboardMetrics dashboard(LocalDate today) {
        synchronized (store.lock()) {
            List<Transaction> all = txDao.readAllJoined();
            BigDecimal revenue = BigDecimal.ZERO;
            long count = 0;
            for (Transaction t : all) {
                if (t.occurredAt().toLocalDate().equals(today)) { count++; revenue = revenue.add(t.tollFee()); }
            }
            Set<Long> activeOps = new HashSet<>();
            Map<Long, String[]> users = loadUsers();
            for (String[] s : store.read("shift_sessions.csv", new String[]{"shift_id","operator_id","started_at","ended_at","status"})) {
                if ("ACTIVE".equals(CsvStore.get(s,4))) {
                    long opId = CsvStore.parseLong(s[1], -1);
                    String[] u = users.get(opId);
                    if (u != null && "OPERATOR".equals(CsvStore.get(u,4)) && CsvStore.parseBool(CsvStore.get(u,5))) activeOps.add(opId);
                }
            }
            List<Transaction> recent = new ArrayList<>(all);
            recent.sort(Comparator.comparing(Transaction::occurredAt).reversed());
            if (recent.size() > 8) recent = new ArrayList<>(recent.subList(0,8));
            return new DashboardMetrics(revenue.setScale(2, java.math.RoundingMode.HALF_UP), count, activeOps.size(), List.copyOf(recent));
        }
    }

    public Map<Integer,Integer> trafficByHour(ReportPeriod period) {
        synchronized (store.lock()) {
            Map<Integer,Integer> buckets = new HashMap<>();
            for (Transaction t : txDao.readAllJoined()) {
                var ts = t.occurredAt();
                if (!ts.isBefore(period.startInclusive()) && ts.isBefore(period.endExclusive())) {
                    buckets.merge(ts.getHour(), 1, Integer::sum);
                }
            }
            return Map.copyOf(buckets);
        }
    }

    public List<CategoryRevenue> revenueByCategory(ReportPeriod period) {
        synchronized (store.lock()) {
            Map<String, long[]> map = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            Map<String, BigDecimal> sums = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for (Transaction t : txDao.readAllJoined()) {
                var ts = t.occurredAt();
                if (ts.isBefore(period.startInclusive()) || !ts.isBefore(period.endExclusive())) continue;
                String name = t.category().name();
                map.computeIfAbsent(name, k -> new long[]{0});
                map.get(name)[0]++;
                sums.merge(name, t.tollFee(), BigDecimal::add);
            }
            List<CategoryRevenue> out = new ArrayList<>();
            for (var e : map.entrySet()) out.add(new CategoryRevenue(e.getKey(), e.getValue()[0], sums.getOrDefault(e.getKey(), BigDecimal.ZERO)));
            return List.copyOf(out);
        }
    }

    public List<PaymentRevenue> revenueByPaymentMode(ReportPeriod period) {
        synchronized (store.lock()) {
            Map<Transaction.PaymentMode, long[]> counts = new EnumMap<>(Transaction.PaymentMode.class);
            Map<Transaction.PaymentMode, BigDecimal> sums = new EnumMap<>(Transaction.PaymentMode.class);
            for (Transaction t : txDao.readAllJoined()) {
                var ts = t.occurredAt();
                if (ts.isBefore(period.startInclusive()) || !ts.isBefore(period.endExclusive())) continue;
                counts.computeIfAbsent(t.paymentMode(), k -> new long[]{0})[0]++;
                sums.merge(t.paymentMode(), t.tollFee(), BigDecimal::add);
            }
            List<PaymentRevenue> out = new ArrayList<>();
            for (var mode : counts.keySet()) out.add(new PaymentRevenue(mode, counts.get(mode)[0], sums.getOrDefault(mode, BigDecimal.ZERO)));
            out.sort(Comparator.comparing(r -> r.paymentMode().name()));
            return List.copyOf(out);
        }
    }

    private Map<Long, String[]> loadUsers() {
        Map<Long, String[]> map = new HashMap<>();
        for (String[] u : store.read("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"})) map.put(CsvStore.parseLong(u[0],-1), u);
        return map;
    }
}
