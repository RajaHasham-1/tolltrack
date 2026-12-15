package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.*;
import com.tolltrack.storage.CsvStore;
import com.tolltrack.storage.StorageException;
import com.tolltrack.util.ReconciliationCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class ShiftSummaryDao {
    private static final String SHIFT_FILE = "shift_sessions.csv";
    private static final String[] SHIFT_HEADER = {"shift_id","operator_id","started_at","ended_at","status"};
    private static final String SUMMARY_FILE = "shift_summaries.csv";
    private static final String[] SUMMARY_HEADER = {"summary_id","shift_id","total_vehicles","total_revenue","expected_cash","physical_cash","discrepancy","reconciliation_status","created_at"};
    private static final String AUDIT_FILE = "audit_logs.csv";
    private static final String[] AUDIT_HEADER = {"audit_id","actor_id","action","target_entity","details","occurred_at"};
    private static final String TX_FILE = "transactions.csv";
    private static final String[] TX_HEADER = {"transaction_id","vehicle_registration","category_id","occurred_at","toll_fee","payment_mode","operator_id","shift_id"};
    private static final String USERS_FILE = "users.csv";
    private static final String[] USERS_HEADER = {"user_id","username","password_hash","full_name","role","active"};

    private final CsvStore store;
    public ShiftSummaryDao(ConnectionFactory connections) { this.store = connections.store(); }

    public ShiftOverview currentOverview(AuthenticatedSession operator) {
        synchronized (store.lock()) {
            String[] shift = findShift(operator.activeShiftId());
            if (shift == null || CsvStore.parseLong(shift[1],-1)!=operator.userId() || !"ACTIVE".equals(shift[4]))
                throw new StorageException("No active shift found. Sign in again to start a new shift.");
            LocalDateTime started = CsvStore.parseDateTime(shift[2]);
            Totals totals = aggregate(operator.activeShiftId());
            return new ShiftOverview(operator.activeShiftId(), started, totals.count, totals.revenue, totals.cash, totals.byMode);
        }
    }

    public ShiftSummary close(AuthenticatedSession operator, BigDecimal physicalCash) {
        synchronized (store.lock()) {
            String[] user = findUser(operator.userId());
            if (user == null || !"OPERATOR".equals(user[4]) || !CsvStore.parseBool(user[5])) throw new StorageException("Operator account is not active.");
            List<String[]> shifts = store.read(SHIFT_FILE, SHIFT_HEADER);
            String[] shift = null;
            for (String[] s : shifts) if (CsvStore.parseLong(s[0],-1)==operator.activeShiftId()) { shift = s; break; }
            if (shift == null || CsvStore.parseLong(shift[1],-1)!=operator.userId() || !"ACTIVE".equals(shift[4]))
                throw new StorageException("Shift is already ended or is not owned by this operator.");
            // ensure no existing summary
            for (String[] s : store.read(SUMMARY_FILE, SUMMARY_HEADER)) {
                if (CsvStore.parseLong(s[1],-1)==operator.activeShiftId()) throw new StorageException("Shift already has a summary.");
            }
            Totals totals = aggregate(operator.activeShiftId());
            ReconciliationCalculator.Result reconciliation = ReconciliationCalculator.calculate(totals.cash, physicalCash);
            LocalDateTime now = LocalDateTime.now();
            long summaryId = store.nextId("summary_id");
            List<String[]> summaries = store.read(SUMMARY_FILE, SUMMARY_HEADER);
            summaries.add(new String[]{String.valueOf(summaryId), String.valueOf(operator.activeShiftId()), String.valueOf(totals.count),
                    totals.revenue.toPlainString(), reconciliation.expectedCash().toPlainString(), reconciliation.physicalCash().toPlainString(),
                    reconciliation.discrepancy().toPlainString(), reconciliation.status().name(), now.toString()});
            store.write(SUMMARY_FILE, SUMMARY_HEADER, summaries);

            shift[3] = now.toString();
            shift[4] = "ENDED";
            store.write(SHIFT_FILE, SHIFT_HEADER, shifts);

            audit(operator.userId(), "SHIFT_CLOSED", "shift_sessions", operator.activeShiftId(),
                    "Shift closed with summary " + summaryId + "; vehicles=" + totals.count + "; totalRevenue=" + totals.revenue.toPlainString()
                            + "; expectedCash=" + reconciliation.expectedCash().toPlainString() + "; physicalCash=" + reconciliation.physicalCash().toPlainString()
                            + "; discrepancy=" + reconciliation.discrepancy().toPlainString() + "; status=" + reconciliation.status().name());
            return new ShiftSummary(summaryId, operator.activeShiftId(), totals.count, totals.revenue,
                    reconciliation.expectedCash(), reconciliation.physicalCash(), reconciliation.discrepancy(), reconciliation.status(), now);
        }
    }

    public List<ShiftAuditRecord> search(ShiftAuditFilter filter) {
        synchronized (store.lock()) {
            Map<Long, String[]> users = loadUsers();
            Map<Long, String[]> shifts = new HashMap<>();
            for (String[] s : store.read(SHIFT_FILE, SHIFT_HEADER)) shifts.put(CsvStore.parseLong(s[0],0), s);
            List<ShiftAuditRecord> out = new ArrayList<>();
            for (String[] r : store.read(SUMMARY_FILE, SUMMARY_HEADER)) {
                long shiftId = CsvStore.parseLong(r[1],0);
                String[] sh = shifts.get(shiftId); if (sh == null) continue;
                long opId = CsvStore.parseLong(sh[1],0);
                String[] u = users.get(opId);
                String name = u == null ? "Unknown" : CsvStore.get(u,3);
                LocalDateTime started = CsvStore.parseDateTime(sh[2]);
                LocalDateTime ended = CsvStore.parseDateTime(sh[3]);
                ShiftAuditRecord rec = new ShiftAuditRecord(CsvStore.parseLong(r[0],0), shiftId, opId, name, started, ended,
                        CsvStore.parseInt(r[2],0), CsvStore.parseMoney(r[3]), CsvStore.parseMoney(r[4]), CsvStore.parseMoney(r[5]),
                        CsvStore.parseMoney(r[6]), ReconciliationStatus.valueOf(r[7]), CsvStore.parseDateTime(r[8]));
                if (filter.startDate() != null && started.toLocalDate().isBefore(filter.startDate())) continue;
                if (filter.endDate() != null && started.toLocalDate().isAfter(filter.endDate())) continue;
                if (filter.operatorId() != null && opId != filter.operatorId()) continue;
                if (filter.status() != null && rec.status() != filter.status()) continue;
                out.add(rec);
            }
            out.sort(Comparator.comparing(ShiftAuditRecord::startedAt).reversed());
            if (out.size() > 1000) return List.copyOf(out.subList(0,1000));
            return List.copyOf(out);
        }
    }

    public List<OperatorOption> operatorsWithSummaries() {
        synchronized (store.lock()) {
            Set<Long> ops = new HashSet<>();
            Map<Long, Long> shiftToOp = new HashMap<>();
            for (String[] s : store.read(SHIFT_FILE, SHIFT_HEADER)) shiftToOp.put(CsvStore.parseLong(s[0],0), CsvStore.parseLong(s[1],0));
            for (String[] r : store.read(SUMMARY_FILE, SUMMARY_HEADER)) {
                Long op = shiftToOp.get(CsvStore.parseLong(r[1],0)); if (op != null) ops.add(op);
            }
            Map<Long,String[]> users = loadUsers();
            List<OperatorOption> out = new ArrayList<>();
            for (Long id : ops) { String[] u = users.get(id); if (u != null) out.add(new OperatorOption(id, u[3])); }
            out.sort(Comparator.comparing(OperatorOption::fullName, String.CASE_INSENSITIVE_ORDER));
            return List.copyOf(out);
        }
    }

    public ShiftAuditDetail inspect(long summaryId, long adminId) {
        synchronized (store.lock()) {
            Map<Long, String[]> users = loadUsers();
            Map<Long, String[]> shifts = new HashMap<>();
            for (String[] s : store.read(SHIFT_FILE, SHIFT_HEADER)) shifts.put(CsvStore.parseLong(s[0],0), s);
            ShiftAuditRecord record = null;
            for (String[] r : store.read(SUMMARY_FILE, SUMMARY_HEADER)) {
                if (CsvStore.parseLong(r[0],-1) != summaryId) continue;
                long shiftId = CsvStore.parseLong(r[1],0); String[] sh = shifts.get(shiftId);
                if (sh == null) throw new StorageException("Shift summary was not found.");
                long opId = CsvStore.parseLong(sh[1],0); String[] u = users.get(opId);
                record = new ShiftAuditRecord(summaryId, shiftId, opId, u==null?"Unknown":u[3], CsvStore.parseDateTime(sh[2]),
                        CsvStore.parseDateTime(sh[3]), CsvStore.parseInt(r[2],0), CsvStore.parseMoney(r[3]), CsvStore.parseMoney(r[4]),
                        CsvStore.parseMoney(r[5]), CsvStore.parseMoney(r[6]), ReconciliationStatus.valueOf(r[7]), CsvStore.parseDateTime(r[8]));
                break;
            }
            if (record == null) throw new StorageException("Shift summary was not found.");
            Totals totals = aggregate(record.shiftId());
            audit(adminId, "SHIFT_SUMMARY_INSPECTED", "shift_summaries", summaryId, "Admin inspected shift " + record.shiftId() + " summary " + summaryId);
            return new ShiftAuditDetail(record, totals.count, totals.revenue, totals.cash, totals.byMode);
        }
    }

    private Totals aggregate(long shiftId) {
        EnumMap<Transaction.PaymentMode, BigDecimal> modes = new EnumMap<>(Transaction.PaymentMode.class);
        for (Transaction.PaymentMode m : Transaction.PaymentMode.values()) modes.put(m, new BigDecimal("0.00"));
        int count = 0; BigDecimal revenue = new BigDecimal("0.00");
        for (String[] t : store.read(TX_FILE, TX_HEADER)) {
            if (CsvStore.parseLong(CsvStore.get(t,7), -1) != shiftId) continue;
            count++;
            BigDecimal fee = CsvStore.parseMoney(CsvStore.get(t,4));
            revenue = revenue.add(fee);
            Transaction.PaymentMode mode = Transaction.PaymentMode.valueOf(CsvStore.get(t,5));
            modes.put(mode, modes.get(mode).add(fee));
        }
        Map<Transaction.PaymentMode, BigDecimal> modeTotals = Map.copyOf(modes);
        return new Totals(count, ReconciliationCalculator.money(revenue), ReconciliationCalculator.expectedCashFromPaymentModes(modeTotals), modeTotals);
    }

    private void audit(long actorId, String action, String entity, long targetId, String details) {
        List<String[]> rows = store.read(AUDIT_FILE, AUDIT_HEADER);
        long id = store.nextId("audit_id");
        rows.add(new String[]{String.valueOf(id), String.valueOf(actorId), action, entity, "target=" + targetId + "; " + details, LocalDateTime.now().toString()});
        store.write(AUDIT_FILE, AUDIT_HEADER, rows);
    }

    private String[] findShift(long id) { for (String[] r : store.read(SHIFT_FILE, SHIFT_HEADER)) if (CsvStore.parseLong(r[0],-1)==id) return r; return null; }
    private String[] findUser(long id) { for (String[] r : store.read(USERS_FILE, USERS_HEADER)) if (CsvStore.parseLong(r[0],-1)==id) return r; return null; }
    private Map<Long,String[]> loadUsers() { Map<Long,String[]> m=new HashMap<>(); for(String[] r: store.read(USERS_FILE,USERS_HEADER)) m.put(CsvStore.parseLong(r[0],-1),r); return m; }
    private record Totals(int count, BigDecimal revenue, BigDecimal cash, Map<Transaction.PaymentMode, BigDecimal> byMode) { }
}
