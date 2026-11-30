package com.ginnie3112x.xviewer;

import com.helger.diagnostics.error.IError;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.diagnostics.error.level.EErrorLevel;
import com.helger.diver.api.coord.DVRCoordinate;
import com.helger.en16931.basics.EEN16931Edition;
import com.helger.phive.api.execute.ValidationExecutionManager;
import com.helger.phive.api.executorset.IValidationExecutorSet;
import com.helger.phive.api.executorset.ValidationExecutorSetRegistry;
import com.helger.phive.api.result.ValidationResultList;
import com.helger.phive.api.validity.IValidityDeterminator;
import com.helger.phive.en16931.EN16931Validation;
import com.helger.phive.xml.source.IValidationSourceXML;
import com.helger.phive.xml.source.ValidationSourceXML;
import com.helger.phive.xrechnung.XRechnungValidation;
import com.helger.xml.serialize.read.DOMReader;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class InvoiceValidationService {
  private final ValidationExecutorSetRegistry<IValidationSourceXML> registry = new ValidationExecutorSetRegistry<>();

  public InvoiceValidationService() {
    EN16931Validation.initEN16931(registry);
    XRechnungValidation.initXRechnung(registry);
  }

  public Map<String, Object> validate(byte[] xml, String fileName, String syntax, boolean creditNote, EEN16931Edition edition) {
    if (edition == EEN16931Edition.EN2026) {
      return Map.of("status", "unsupported", "ruleset", "", "message",
          "Die installierten XRechnung-Regeln (3.0.2) validieren die EN-16931-Ausgabe 2017. Für diese Datei wird kein falsches Prüfergebnis ausgewiesen.",
          "errors", List.of());
    }

    String artefact = "cii";
    if ("UBL".equals(syntax)) artefact = creditNote ? "ubl-creditnote" : "ubl-invoice";
    DVRCoordinate id = DVRCoordinate.create("de.xrechnung", artefact, "3.0.2");
    IValidationExecutorSet<IValidationSourceXML> ves = registry.getOfID(id);
    if (ves == null) {
      return Map.of("status", "unavailable", "ruleset", id.getAsString(), "message", "XRechnung-Regelsatz 3.0.2 ist nicht registriert.", "errors", List.of());
    }

    Document document = DOMReader.readXMLDOM(xml);
    if (document == null) {
      return Map.of("status", "invalid-xml", "ruleset", id.getAsString(), "message", "Die Datei ist kein wohlgeformtes XML.", "errors", List.of());
    }
    IValidationSourceXML source = ValidationSourceXML.create(fileName, document);
    ValidationResultList result = ValidationExecutionManager.executeValidation(IValidityDeterminator.createDefault(), ves, source);
    List<Map<String, String>> errors = new ArrayList<>();
    for (IError error : result.getAllErrors()) {
      Map<String, String> item = new LinkedHashMap<>();
      item.put("severity", error.getErrorLevel() == EErrorLevel.WARN ? "warning" : "error");
      item.put("code", stringProperty(error, "getErrorID"));
      item.put("field", stringProperty(error, "getErrorFieldName"));
      item.put("location", stringProperty(error, "getErrorLocation"));
      item.put("message", error.getErrorText(Locale.GERMAN));
      errors.add(item);
    }
    boolean hasErrors = result.containsAtLeastOneError();
    return Map.of("status", hasErrors ? "invalid" : "valid", "ruleset", id.getAsString(),
        "message", hasErrors ? "Die Rechnung enthält Validierungsfehler." : "Keine Fehler im angewendeten XRechnung-Regelsatz gefunden.",
        "errors", errors);
  }

  private static String stringProperty(Object target, String methodName) {
    try {
      Method method = target.getClass().getMethod(methodName);
      Object value = method.invoke(target);
      return value == null ? "" : String.valueOf(value);
    } catch (ReflectiveOperationException ignored) {
      return "";
    }
  }
}
