package com.ginnie3112x.xviewer;

import com.helger.diagnostics.error.IError;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.phlox.api.model.PhloxInvoice;
import com.helger.phlox.cii.CiiInvoiceReader;
import com.helger.phlox.html.HtmlInvoiceWriter;
import com.helger.phlox.html.HtmlRenderContext;
import com.helger.phlox.pdf.PdfInvoiceWriter;
import com.helger.phlox.pdf.PdfRenderContext;
import com.helger.phlox.ubl.UblInvoiceReader;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class InvoiceService {
  private static final int MAX_XML_BYTES = 10 * 1024 * 1024;
  private final InvoiceValidationService validationService;

  public InvoiceService(InvoiceValidationService validationService) {
    this.validationService = validationService;
  }

  public ProcessedInvoice read(byte[] xml, String originalName, boolean annotateBtIds) {
    if (xml == null || xml.length == 0) throw new IllegalArgumentException("Die XML-Datei ist leer.");
    if (xml.length > MAX_XML_BYTES) throw new IllegalArgumentException("Die XML-Datei darf höchstens 10 MB groß sein.");
    String prefix = new String(xml, 0, Math.min(xml.length, 4096), StandardCharsets.UTF_8).toUpperCase(Locale.ROOT);
    if (prefix.contains("<!DOCTYPE") || prefix.contains("<!ENTITY")) {
      throw new IllegalArgumentException("DOCTYPE- und Entity-Deklarationen sind aus Sicherheitsgründen nicht erlaubt.");
    }

    ErrorList readerMessages = new ErrorList();
    boolean cii = prefix.contains("CROSSINDUSTRYINVOICE");
    String syntax = cii ? "CII" : "UBL";
    PhloxInvoice invoice = cii
        ? CiiInvoiceReader.autoDetect().read(new ByteArrayInputStream(xml), readerMessages)
        : UblInvoiceReader.autoDetect().read(new ByteArrayInputStream(xml), readerMessages);
    if (invoice == null || readerMessages.containsAtLeastOneError()) {
      String message = readerMessages.isEmpty() ? "Die Datei konnte nicht als EN-16931-Rechnung gelesen werden." : readerMessages.get(0).getErrorText(Locale.GERMAN);
      throw new IllegalArgumentException(message);
    }

    String fileName = safeFileName(originalName);
    HtmlRenderContext htmlContext = new HtmlRenderContext().setLocale(Locale.GERMAN).setAnnotateBtIDs(annotateBtIds);
    String html = new HtmlInvoiceWriter().writeAsString(invoice, htmlContext);
    Map<String, Object> summary = invoiceSummary(invoice, syntax, fileName);
    Map<String, Object> validation = validationService.validate(xml, fileName, syntax, invoice.isCreditNote(), invoice.getEdition());
    List<Map<String, String>> warnings = new ArrayList<>();
    for (IError error : readerMessages) {
      warnings.add(Map.of("severity", "warning", "message", error.getErrorText(Locale.GERMAN)));
    }
    return new ProcessedInvoice(summary, html, validation, warnings);
  }

  public byte[] renderPdf(byte[] xml, String originalName) {
    ProcessedInvoice processed = read(xml, originalName, false);
    // Re-read into the canonical Phlox model rather than building a PDF from extracted fields.
    String syntax = String.valueOf(processed.summary().get("syntax"));
    ErrorList errors = new ErrorList();
    PhloxInvoice invoice = "CII".equals(syntax)
        ? CiiInvoiceReader.autoDetect().read(new ByteArrayInputStream(xml), errors)
        : UblInvoiceReader.autoDetect().read(new ByteArrayInputStream(xml), errors);
    if (invoice == null || errors.containsAtLeastOneError()) throw new IllegalArgumentException("Die Rechnung konnte nicht für den PDF-Export gelesen werden.");
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    new PdfInvoiceWriter().writeTo(invoice, new PdfRenderContext().setLocale(Locale.GERMAN), out);
    return out.toByteArray();
  }

  private static Map<String, Object> invoiceSummary(PhloxInvoice invoice, String syntax, String fileName) {
    Map<String, Object> summary = new LinkedHashMap<>();
    summary.put("fileName", fileName);
    summary.put("syntax", syntax);
    summary.put("edition", invoice.getEdition() == null ? "" : invoice.getEdition().getID());
    summary.put("kind", invoice.isCreditNote() ? "Gutschrift" : "Rechnung");
    summary.put("number", nullToEmpty(invoice.getNumber()));
    summary.put("issueDate", invoice.getIssueDate() == null ? "" : invoice.getIssueDate().toString());
    summary.put("dueDate", invoice.getPaymentDueDate() == null ? "" : invoice.getPaymentDueDate().toString());
    summary.put("currency", nullToEmpty(invoice.getCurrency()));
    summary.put("seller", nullToEmpty(invoice.getSeller().getName()));
    summary.put("buyer", nullToEmpty(invoice.getBuyer().getName()));
    summary.put("lineCount", invoice.lines().size());
    summary.put("specification", nullToEmpty(invoice.getProcessControl().getSpecificationIdentifier()));
    return summary;
  }

  private static String safeFileName(String name) {
    if (name == null || name.isBlank()) return "invoice.xml";
    String base = name.replace('\\', '/');
    base = base.substring(base.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._-]", "_");
    return base.isBlank() ? "invoice.xml" : base;
  }

  private static String nullToEmpty(String value) { return value == null ? "" : value; }

  public record ProcessedInvoice(Map<String, Object> summary, String html, Map<String, Object> validation, List<Map<String, String>> warnings) {}
}
