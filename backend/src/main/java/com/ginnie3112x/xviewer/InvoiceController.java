package com.ginnie3112x.xviewer;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/invoice")
public class InvoiceController {
  private final InvoiceService invoiceService;

  public InvoiceController(InvoiceService invoiceService) { this.invoiceService = invoiceService; }

  @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public Map<String, Object> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam(defaultValue = "false") boolean annotateBtIds) throws Exception {
    InvoiceService.ProcessedInvoice processed = invoiceService.read(file.getBytes(), file.getOriginalFilename(), annotateBtIds);
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("invoice", processed.summary());
    response.put("html", processed.html());
    response.put("validation", processed.validation());
    response.put("warnings", processed.warnings());
    return response;
  }

  @PostMapping(value = "/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_PDF_VALUE)
  public ResponseEntity<byte[]> pdf(@RequestParam("file") MultipartFile file) throws Exception {
    byte[] pdf = invoiceService.renderPdf(file.getBytes(), file.getOriginalFilename());
    String name = file.getOriginalFilename() == null ? "rechnung.pdf" : file.getOriginalFilename().replaceAll("(?i)\\.xml$", "") + ".pdf";
    return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
        .body(pdf);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException exception) {
    return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage() == null ? "Ungültige Rechnung." : exception.getMessage()));
  }
}
