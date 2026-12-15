package com.tolltrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class ReportExportServiceTest {
 @Test void csvEscapesCommasQuotesAndNewlines(){assertEquals("\"Oak, Main\"",ReportExportService.csv("Oak, Main"));assertEquals("\"Lane \"\"A\"\"\"",ReportExportService.csv("Lane \"A\""));assertEquals("\"first\nsecond\"",ReportExportService.csv("first\nsecond"));assertEquals("plain",ReportExportService.csv("plain"));}
}
