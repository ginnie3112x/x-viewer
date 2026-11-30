package com.ginnie3112x.xviewer;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class InvoiceController {

  @PostMapping("/invoice/upload")
  public Map<String, Object> upload(@RequestParam("file") MultipartFile file) throws Exception {
    String xml = new String(file.getBytes(), StandardCharsets.UTF_8);
    boolean ubl = xml.contains("urn:oasis:names:specification:ubl:schema:xsd");
    boolean cii = xml.contains("CrossIndustryInvoice") || xml.contains("rsm:CrossIndustryInvoice");

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("fileName", file.getOriginalFilename());
    response.put("syntax", ubl ? "UBL" : cii ? "CII" : "UNKNOWN");
    response.put("invoice", invoicePreview(xml));
    response.put("fields", extractFields(xml));
    response.put("validations", Collections.emptyList());
    return response;
  }

  private Map<String, Object> invoicePreview(String xml) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("number", value(xml, "ID"));
    m.put("issueDate", value(xml, "IssueDate"));
    m.put("dueDate", value(xml, "DueDate"));
    m.put("seller", value(xml, "RegistrationName"));
    m.put("buyer", value(xml, "RegistrationName", 1));
    m.put("currency", value(xml, "DocumentCurrencyCode"));
    m.put("total", value(xml, "TaxInclusiveAmount"));
    m.put("subtotal", value(xml, "LineExtensionAmount"));
    m.put("tax", value(xml, "TaxAmount"));
    return m;
  }

  private List<Map<String, String>> extractFields(String xml) {
    List<Map<String, String>> fields = new ArrayList<>();
    addField(fields, "BT-1", "Rechnungsnummer", value(xml, "ID"));
    addField(fields, "BT-2", "Rechnungsdatum", value(xml, "IssueDate"));
    addField(fields, "BT-9", "Fälligkeitsdatum", value(xml, "DueDate"));
    addField(fields, "BT-27", "Lieferantenname", value(xml, "RegistrationName"));
    addField(fields, "BT-48", "Gesamtbetrag inkl. Umsatzsteuer", value(xml, "TaxInclusiveAmount"));
    addField(fields, "BT-106", "Summe Nettobeträge", value(xml, "LineExtensionAmount"));
    addField(fields, "BT-110", "Umsatzsteuerbetrag", value(xml, "TaxAmount"));
    return fields;
  }

  private void addField(List<Map<String, String>> fields, String bt, String label, String value) {
    Map<String, String> f = new LinkedHashMap<>();
    f.put("id", bt); f.put("label", label); f.put("value", value);
    fields.add(f);
  }

  private String value(String xml, String localName) { return value(xml, localName, 0); }

  private String value(String xml, String localName, int occurrence) {
    String pattern = "><";
    java.util.regex.Pattern r = java.util.regex.Pattern.compile(">");
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:<[^:>]+:)?[" + localName + "][^>]*>([^<]*)<")
      .matcher(xml);
    int i = 0;
    while (m.find()) {
      if (i++ == occurrence) return m.group(1).trim();
    }
    return "—";
  }
}
