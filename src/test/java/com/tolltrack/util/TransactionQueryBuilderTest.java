package com.tolltrack.util;

import static org.junit.jupiter.api.Assertions.*;
import com.tolltrack.model.TransactionFilter;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TransactionQueryBuilderTest {
    @Test void emptyFiltersReturnLatestFifty() {
        var query = TransactionQueryBuilder.build(new TransactionFilter("", null, null, null));
        assertEquals(50, query.limit()); assertTrue(query.sql().contains("ORDER BY t.occurred_at DESC LIMIT ?")); assertEquals(1, query.parameters().size());
    }
    @Test void suppliedFiltersUsePlaceholdersAndParameterValues() {
        var query = TransactionQueryBuilder.build(new TransactionFilter("ZX-9", LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-02"), 7L));
        assertEquals(500, query.limit()); assertEquals(5, query.parameters().size());
        assertFalse(query.sql().contains("ZX-9")); assertTrue(query.sql().contains("t.vehicle_registration = ?")); assertTrue(query.sql().contains("t.category_id = ?"));
    }
}
