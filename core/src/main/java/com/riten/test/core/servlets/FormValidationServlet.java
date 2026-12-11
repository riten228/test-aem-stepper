package com.riten.test.core.servlets;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Servlet for handling form field validation via AJAX
 * Path: /api/forms/validate
 */
@Component(
  service = Servlet.class,
  property = {
    "sling.servlet.paths=/api/forms/validate",
    "sling.servlet.methods=POST",
    "sling.servlet.extensions=json"
  }
)
public class FormValidationServlet extends org.apache.sling.api.servlets.SlingAllMethodsServlet {

  private static final Logger LOG = LoggerFactory.getLogger(FormValidationServlet.class);
  private static final long serialVersionUID = 1L;
  private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

  @Override
  protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
    throws ServletException, IOException {

    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");

    try {
      String fieldName = request.getParameter("fieldName");
      String fieldValue = request.getParameter("fieldValue");
      String fieldType = request.getParameter("fieldType");
      String stepIndex = request.getParameter("stepIndex");

      LOG.debug("Validating field: {} (type: {}) in step: {}", fieldName, fieldType, stepIndex);

      boolean isValid = validateField(fieldName, fieldValue, fieldType);
      writeResponse(response, isValid, fieldName);

    } catch (Exception e) {
      LOG.error("Error during form validation", e);
      writeErrorResponse(response, "Validation error: " + e.getMessage());
    }
  }

  private boolean validateField(String fieldName, String fieldValue, String fieldType) {
    if (fieldValue == null || fieldValue.trim().isEmpty()) {
      return false;
    }

    String type = fieldType != null ? fieldType.toLowerCase() : "text";

    switch (type) {
      case "email":
        return isValidEmail(fieldValue);
      case "phone":
      case "tel":
        return isValidPhone(fieldValue);
      case "number":
        return isValidNumber(fieldValue);
      case "url":
        return isValidUrl(fieldValue);
      case "date":
        return isValidDate(fieldValue);
      default:
        return !fieldValue.trim().isEmpty();
    }
  }

  private boolean isValidEmail(String email) {
    String emailRegex = "^[A-Za-z0-9+_.-]+@(.+)$";
    return email.matches(emailRegex);
  }

  private boolean isValidPhone(String phone) {
    return phone.replaceAll("[\\s\\-\\(\\)]", "").matches("[0-9+]{7,}");
  }

  private boolean isValidNumber(String number) {
    try {
      Double.parseDouble(number);
      return true;
    } catch (NumberFormatException e) {
      return false;
    }
  }

  private boolean isValidUrl(String url) {
    try {
      new java.net.URL(url);
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  private boolean isValidDate(String date) {
    String dateRegex = "^(\\d{4}-\\d{2}-\\d{2}|\\d{2}/\\d{2}/\\d{4})$";
    return date.matches(dateRegex);
  }

  private void writeResponse(SlingHttpServletResponse response, boolean isValid, String fieldName)
    throws IOException {
    Map<String, Object> result = new HashMap<>();
    result.put("valid", isValid);
    result.put("fieldName", fieldName);
    result.put("timestamp", System.currentTimeMillis());

    response.setStatus(SlingHttpServletResponse.SC_OK);
    response.getWriter().write(gson.toJson(result));
  }

  private void writeErrorResponse(SlingHttpServletResponse response, String message)
    throws IOException {
    Map<String, Object> result = new HashMap<>();
    result.put("valid", false);
    result.put("error", message);
    result.put("timestamp", System.currentTimeMillis());

    response.setStatus(SlingHttpServletResponse.SC_BAD_REQUEST);
    response.getWriter().write(gson.toJson(result));
  }
}
