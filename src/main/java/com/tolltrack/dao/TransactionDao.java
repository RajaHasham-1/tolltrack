package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.*;
import com.tolltrack.storage.CsvStore;
import com.tolltrack.storage.StorageException;
import com.tolltrack.util.TransactionQueryBuilder;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public final class TransactionDao {
    private static final String FILE = "transactions.csv";
    private static final String[] HEADER = {"transaction_id","vehicle_registration","category_id","occurred_at","toll_fee","payment_mode","operator_id","shift_id"};
    private final CsvStore store;
    public TransactionDao(ConnectionFactory connections) { this.store = connections.store(); }

    public Transaction record(AuthenticatedSession session, String registration, long categoryId, Transaction.PaymentMode mode) {
        synchronized (store.lock()) {
            // validate operator active
            String[] user = findUser(session.userId());
            if (user == null || !"OPERATOR".equals(CsvStore.get(user,4)) || !CsvStore.parseBool(CsvStore.get(user,5)))
                throw new StorageException("Operator account is not active.");
            // validate active shift
            String[] shift = findShift(session.activeShiftId());
            if (shift == null || CsvStore.parseLong(CsvStore.get(shift,1),-1)!=session.userId() || !"ACTIVE".equals(CsvStore.get(shift,4)))
                throw new StorageException("There is no active operator shift.");
            // find category + rate
            String[] cat = findCategory(categoryId);
            String[] rate = findRateByCategory(categoryId);
            if (cat == null || rate == null) throw new StorageException("Category or current toll rate no longer exists.");
            VehicleCategory category = new VehicleCategory(categoryId, CsvStore.get(cat,1));
            BigDecimal fee = CsvStore.parseMoney(CsvStore.get(rate,2));

            UUID id = UUID.randomUUID();
            LocalDateTime occurredAt = LocalDateTime.now();
            List<String[]> rows = store.read(FILE, HEADER);
            rows.add(new String[]{id.toString(), registration, String.valueOf(categoryId), occurredAt.toString(),
                    fee.toPlainString(), mode.name(), String.valueOf(session.userId()), String.valueOf(session.activeShiftId())});
            store.write(FILE, HEADER, rows);
            return new Transaction(id, registration, category, occurredAt, fee, mode, session.userId(), session.fullName(), session.activeShiftId());
        }
    }

    public List<Transaction> search(TransactionFilter filter) {
        synchronized (store.lock()) {
            List<Transaction> all = readAllJoined();
            String reg = filter.registration() == null ? "" : filter.registration().trim().toUpperCase(Locale.ROOT);
            Long cat = filter.categoryId();
            var start = filter.startDate();
            var end = filter.endDate();
            List<Transaction> out = new ArrayList<>();
            for (Transaction t : all) {
                if (!reg.isEmpty() && !t.vehicleRegistration().toUpperCase(Locale.ROOT).contains(reg)) continue;
                if (cat != null && t.category().categoryId() != cat) continue;
                if (start != null && t.occurredAt().toLocalDate().isBefore(start)) continue;
                if (end != null && t.occurredAt().toLocalDate().isAfter(end)) continue;
                out.add(t);
            }
            out.sort(Comparator.comparing(Transaction::occurredAt).reversed());
            int limit = filter.isEmpty() ? 50 : 500;
            if (out.size() > limit) return List.copyOf(out.subList(0, limit));
            return List.copyOf(out);
        }
    }

    public List<Transaction> recentForShift(long shiftId, int limit) {
        synchronized (store.lock()) {
            List<Transaction> out = new ArrayList<>();
            for (Transaction t : readAllJoined()) {
                if (t.shiftId() == shiftId) out.add(t);
            }
            out.sort(Comparator.comparing(Transaction::occurredAt).reversed());
            int max = Math.min(Math.max(limit, 1), 20);
            if (out.size() > max) out = new ArrayList<>(out.subList(0, max));
            return List.copyOf(out);
        }
    }

    public List<Transaction> readAllJoined() {
        Map<Long, String> categories = new HashMap<>();
        for (String[] c : store.read("vehicle_categories.csv", new String[]{"category_id","name"})) categories.put(CsvStore.parseLong(c[0],0), CsvStore.get(c,1));
        Map<Long, String> users = new HashMap<>();
        for (String[] u : store.read("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"})) users.put(CsvStore.parseLong(u[0],0), CsvStore.get(u,3));
        List<Transaction> out = new ArrayList<>();
        for (String[] r : store.read(FILE, HEADER)) {
            long catId = CsvStore.parseLong(CsvStore.get(r,2),0);
            long opId = CsvStore.parseLong(CsvStore.get(r,6),0);
            String catName = categories.getOrDefault(catId, "Unknown");
            String opName = users.getOrDefault(opId, "Unknown");
            out.add(new Transaction(UUID.fromString(CsvStore.get(r,0)), CsvStore.get(r,1), new VehicleCategory(catId, catName),
                    CsvStore.parseDateTime(CsvStore.get(r,3)), CsvStore.parseMoney(CsvStore.get(r,4)),
                    Transaction.PaymentMode.valueOf(CsvStore.get(r,5)), opId, opName, CsvStore.parseLong(CsvStore.get(r,7),0)));
        }
        return out;
    }

    private String[] findUser(long id) {
        for (String[] r : store.read("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"}))
            if (CsvStore.parseLong(r[0],-1)==id) return r;
        return null;
    }
    private String[] findShift(long id) {
        for (String[] r : store.read("shift_sessions.csv", new String[]{"shift_id","operator_id","started_at","ended_at","status"}))
            if (CsvStore.parseLong(r[0],-1)==id) return r;
        return null;
    }
    private String[] findCategory(long id) {
        for (String[] r : store.read("vehicle_categories.csv", new String[]{"category_id","name"}))
            if (CsvStore.parseLong(r[0],-1)==id) return r;
        return null;
    }
    private String[] findRateByCategory(long catId) {
        for (String[] r : store.read("toll_rates.csv", new String[]{"rate_id","category_id","amount","last_updated_at"}))
            if (CsvStore.parseLong(CsvStore.get(r,1),-1)==catId) return r;
        return null;
    }
}
