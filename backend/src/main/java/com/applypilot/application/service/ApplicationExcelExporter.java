package com.applypilot.application.service;

import com.applypilot.application.dto.ApplicationResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Writes the small OOXML package needed for a single Excel worksheet. */
public final class ApplicationExcelExporter {
    private static final String[] HEADERS = {"Company", "Position", "Location", "Status", "Applied via", "HR email", "HR phone", "Applied at (UTC)", "Updated at (UTC)", "Record ID"};
    private static final String SPREADSHEET_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";

    private ApplicationExcelExporter() {}

    public static byte[] export(List<ApplicationResponse> applications) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            add(zip, "[Content_Types].xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>
                """);
            add(zip, "_rels/.rels", """
                <?xml version="1.0" encoding="UTF-8"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """);
            add(zip, "xl/workbook.xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets><sheet name="Applications" sheetId="1" r:id="rId1"/></sheets>
                </workbook>
                """);
            add(zip, "xl/_rels/workbook.xml.rels", """
                <?xml version="1.0" encoding="UTF-8"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>
                """);
            add(zip, "xl/worksheets/sheet1.xml", worksheet(applications));
            zip.finish();
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create the application spreadsheet", exception);
        }
    }

    private static String worksheet(List<ApplicationResponse> applications) {
        StringBuilder xml = new StringBuilder(2048 + applications.size() * 500);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        xml.append("<worksheet xmlns=\"").append(SPREADSHEET_NS).append("\">");
        xml.append("<dimension ref=\"A1:J").append(applications.size() + 1).append("\"/>");
        xml.append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>");
        xml.append("<cols><col min=\"1\" max=\"1\" width=\"28\" customWidth=\"1\"/><col min=\"2\" max=\"2\" width=\"38\" customWidth=\"1\"/><col min=\"3\" max=\"5\" width=\"25\" customWidth=\"1\"/><col min=\"6\" max=\"6\" width=\"35\" customWidth=\"1\"/><col min=\"7\" max=\"7\" width=\"20\" customWidth=\"1\"/><col min=\"8\" max=\"9\" width=\"27\" customWidth=\"1\"/><col min=\"10\" max=\"10\" width=\"38\" customWidth=\"1\"/></cols>");
        xml.append("<sheetData>");
        appendRow(xml, 1, HEADERS);
        for (int index = 0; index < applications.size(); index++) {
            ApplicationResponse application = applications.get(index);
            appendRow(xml, index + 2, new String[] {
                application.companyName(), application.position(), application.location(),
                application.status(), application.appliedVia(), application.hrEmail(), application.hrPhone(),
                application.appliedAt().toString(), application.updatedAt().toString(), application.id().toString()
            });
        }
        xml.append("</sheetData>");
        if (!applications.isEmpty()) xml.append("<autoFilter ref=\"A1:J").append(applications.size() + 1).append("\"/>");
        xml.append("</worksheet>");
        return xml.toString();
    }

    private static void appendRow(StringBuilder xml, int number, String[] values) {
        xml.append("<row r=\"").append(number).append("\">");
        for (int column = 0; column < values.length; column++) {
            xml.append("<c r=\"").append((char) ('A' + column)).append(number).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">");
            escape(xml, values[column] == null ? "" : values[column]);
            xml.append("</t></is></c>");
        }
        xml.append("</row>");
    }

    private static void escape(StringBuilder xml, String value) {
        for (int index = 0; index < value.length(); index++) {
            char ch = value.charAt(index);
            switch (ch) {
                case '&' -> xml.append("&amp;");
                case '<' -> xml.append("&lt;");
                case '>' -> xml.append("&gt;");
                case '"' -> xml.append("&quot;");
                case '\'' -> xml.append("&apos;");
                default -> xml.append(ch < 0x20 && ch != '\t' && ch != '\n' && ch != '\r' ? ' ' : ch);
            }
        }
    }

    private static void add(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
