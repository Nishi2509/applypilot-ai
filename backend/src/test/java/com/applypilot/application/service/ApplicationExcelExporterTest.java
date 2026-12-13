package com.applypilot.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.applypilot.application.dto.ApplicationResponse;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

class ApplicationExcelExporterTest {
    @Test
    void writesAValidWorksheetAndKeepsUserInputAsText() throws Exception {
        UUID id = UUID.randomUUID();
        Instant applied = Instant.parse("2026-12-02T09:30:00Z");
        ApplicationResponse record = new ApplicationResponse(id, "=HYPERLINK(\"bad\")", "Java Developer", "Ahmedabad", "SENT", "Email", "hr@example.com", "+91 98765 43210", false, applied, applied.minusSeconds(60), applied);
        byte[] file = ApplicationExcelExporter.export(List.of(record));
        Map<String, byte[]> parts = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file), StandardCharsets.UTF_8)) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                parts.put(entry.getName(), zip.readAllBytes());
            }
        }
        assertNotNull(parts.get("[Content_Types].xml"));
        assertNotNull(parts.get("xl/workbook.xml"));
        assertNotNull(parts.get("xl/_rels/workbook.xml.rels"));
        byte[] worksheet = parts.get("xl/worksheets/sheet1.xml");
        assertNotNull(worksheet);

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document sheet = factory.newDocumentBuilder().parse(new ByteArrayInputStream(worksheet));
        assertEquals(2, sheet.getElementsByTagNameNS("*", "row").getLength());
        Element company = (Element) sheet.getElementsByTagNameNS("*", "c").item(10);
        assertEquals("A2", company.getAttribute("r"));
        assertEquals("inlineStr", company.getAttribute("t"));
        assertEquals("=HYPERLINK(\"bad\")", company.getTextContent());
        assertEquals("Email", sheet.getElementsByTagNameNS("*", "c").item(14).getTextContent());
        assertEquals("hr@example.com", sheet.getElementsByTagNameNS("*", "c").item(15).getTextContent());
        assertEquals("+91 98765 43210", sheet.getElementsByTagNameNS("*", "c").item(16).getTextContent());
        assertEquals(applied.toString(), sheet.getElementsByTagNameNS("*", "c").item(17).getTextContent());
        assertEquals(id.toString(), sheet.getElementsByTagNameNS("*", "c").item(19).getTextContent());
    }
}
