package com.tolltrack.util;

import com.tolltrack.model.TransactionFilter;
import java.util.ArrayList;
import java.util.List;

public final class TransactionQueryBuilder {
    public record Query(String sql, List<Object> parameters, int limit) { }
    private TransactionQueryBuilder() { }
    public static Query build(TransactionFilter filter) {
        StringBuilder sql = new StringBuilder("SELECT t.transaction_id,t.vehicle_registration,t.category_id,c.name AS category_name,t.occurred_at,t.toll_fee,t.payment_mode,t.operator_id,u.full_name AS operator_name,t.shift_id FROM transactions t JOIN vehicle_categories c ON c.category_id=t.category_id JOIN users u ON u.user_id=t.operator_id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (filter.registration() != null && !filter.registration().isBlank()) { sql.append(" AND t.vehicle_registration = ?"); params.add(filter.registration().trim()); }
        if (filter.startDate() != null) { sql.append(" AND t.occurred_at >= ?"); params.add(filter.startDate().atStartOfDay()); }
        if (filter.endDate() != null) { sql.append(" AND t.occurred_at < ?"); params.add(filter.endDate().plusDays(1).atStartOfDay()); }
        if (filter.categoryId() != null) { sql.append(" AND t.category_id = ?"); params.add(filter.categoryId()); }
        int limit = filter.isEmpty() ? 50 : 500;
        sql.append(" ORDER BY t.occurred_at DESC LIMIT ?"); params.add(limit);
        return new Query(sql.toString(), List.copyOf(params), limit);
    }
}
