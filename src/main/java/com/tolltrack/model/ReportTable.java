package com.tolltrack.model;

import java.util.List;

public record ReportTable(String title, List<String> headers, List<List<String>> rows) {
    public ReportTable { headers = List.copyOf(headers); rows = rows.stream().map(List::copyOf).toList(); }
}
