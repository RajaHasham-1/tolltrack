package com.tolltrack.service;

import com.tolltrack.model.ReportSnapshot;
import com.tolltrack.model.ReportTable;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ReportExportService {
    public void writeCsv(ReportSnapshot report, Path destination) throws IOException {
        try (var writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
            row(writer, List.of("Report", report.title())); row(writer, List.of("Period", report.periodText()));
            row(writer, List.of("Generated at", report.generatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));
            for (String summary : report.summaryLines()) { int split=summary.indexOf(':'); row(writer, split < 0 ? List.of("Summary",summary) : List.of(summary.substring(0,split),summary.substring(split+1).trim())); }
            for (ReportTable table : report.tables()) {
                row(writer,List.of()); row(writer,List.of(table.title())); row(writer,table.headers());
                for(List<String> values:table.rows()) row(writer,values);
            }
        }
    }
    private void row(java.io.Writer writer, List<String> fields) throws IOException {
        for(int i=0;i<fields.size();i++) { if(i>0) writer.write(','); writer.write(csv(fields.get(i))); }
        writer.write("\r\n");
    }
    public static String csv(String value) {
        String safe=value==null?"":value;
        if(safe.contains(",")||safe.contains("\"")||safe.contains("\n")||safe.contains("\r")) return "\""+safe.replace("\"","\"\"")+"\"";
        return safe;
    }
    public void writePdf(ReportSnapshot report, Path destination) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PdfWriter out = new PdfWriter(document);
            out.line(report.title(), new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 18);
            out.line("Period: " + report.periodText(), new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
            out.line("Generated: " + report.generatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
            out.gap();
            for(String summary:report.summaryLines()) out.line(summary, new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 11);
            for(ReportTable table:report.tables()) {
                out.gap(); out.line(table.title(), new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 13);
                out.line(String.join("   |   ",table.headers()), new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 9);
                for(List<String> row:table.rows()) out.line(String.join("   |   ",row), new PDType1Font(Standard14Fonts.FontName.HELVETICA), 9);
            }
            out.close(); document.save(destination.toFile());
        }
    }
    private static final class PdfWriter {
        private final PDDocument document; private PDPageContentStream stream; private float y=0;
        PdfWriter(PDDocument document) throws IOException { this.document=document; newPage(); }
        void line(String text, PDType1Font font, int size) throws IOException {
            String sanitized=latinSafe(text);
            for(int start=0;start<sanitized.length();start+=100) {
                if(y<55) newPage(); String part=sanitized.substring(start,Math.min(start+100,sanitized.length()));
                stream.beginText(); stream.setFont(font,size); stream.newLineAtOffset(44,y); stream.showText(part); stream.endText(); y-=size+6;
            }
        }
        void gap() { y-=7; }
        private void newPage() throws IOException {
            if(stream!=null) stream.close(); PDPage page=new PDPage(PDRectangle.A4); document.addPage(page);
            stream=new PDPageContentStream(document,page); y=PDRectangle.A4.getHeight()-48;
        }
        void close() throws IOException { if(stream!=null) stream.close(); }
        private String latinSafe(String value) { StringBuilder b=new StringBuilder(); for(int i=0;i<value.length();i++){char c=value.charAt(i);b.append(c>=32&&c<=255?c:'?');}return b.toString(); }
    }
}
