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
 * Servlet for handling form submissions via POST request
 * Path: /api/forms/submit
 */
@Component(
  service = Servlet.class,
  property = {
    "sling.servlet.paths=/api/forms/submit",
    "sling.servlet.methods=POST",
    "sling.servlet.extensions=json"
  }
)
public class FormSubmissionServlet extends org.apache.sling.api.servlets.SlingAllMethodsServlet {

  private static final Logger LOG = LoggerFactory.getLogger(FormSubmissionServlet.class);
  private static final long serialVersionUID = 1L;
  private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

  @Override
  protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
    throws ServletException, IOException {

    LOG.info("Form submission received from: {}", request.getRemoteAddr());
    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");

    try {
      Map<String, Object> formData = extractFormData(request);

      String formId = request.getParameter("formId");
      String formTitle = request.getParameter("formTitle");

      LOG.info("Processing form submission - formId: {}, title: {}", formId, formTitle);

      if (!validateFormData(formData)) {
        LOG.warn("Form validation failed for formId: {}", formId);
        writeErrorResponse(response, "Form validation failed", 400);
        return;
      }

      boolean success = processFormSubmission(formId, formTitle, formData);

      if (success) {
        LOG.info("Form submission successful - formId: {}", formId);
        writeSuccessResponse(response, "Form submitted successfully", formData);
      } else {
        LOG.error("Failed to process form submission - formId: {}", formId);
        writeErrorResponse(response, "Failed to process form submission", 500);
      }

    } catch (Exception e) {
      LOG.error("Error processing form submission", e);
      writeErrorResponse(response, "An error occurred: " + e.getMessage(), 500);
    }
  }

  private Map<String, Object> extractFormData(SlingHttpServletRequest request) {
    Map<String, Object> formData = new HashMap<>();

    request.getParameterMap().forEach((key, values) -> {
      if (values != null && values.length > 0) {
        if (key.startsWith("jcr:") || key.startsWith("_")) {
          return;
        }
        if (values.length == 1) {
          formData.put(key, values[0]);
        } else {
          formData.put(key, values);
        }
      }
    });

    return formData;
  }

  private boolean validateFormData(Map<String, Object> formData) {
    return !formData.isEmpty();
  }

  private boolean processFormSubmission(String formId, String formTitle, Map<String, Object> formData) {
    LOG.info("Processing form: {} - {}", formId, formTitle);
    formData.forEach((key, value) -> {
      LOG.debug("  Form field - {}: {}", key, value);
    });
    return true;
  }

  private void writeSuccessResponse(SlingHttpServletResponse response, String message, Map<String, Object> data)
    throws IOException {
    Map<String, Object> result = new HashMap<>();
    result.put("success", true);
    result.put("message", message);
    result.put("timestamp", System.currentTimeMillis());
    result.put("data", data);

    response.setStatus(SlingHttpServletResponse.SC_OK);
    response.getWriter().write(gson.toJson(result));
  }

  private void writeErrorResponse(SlingHttpServletResponse response, String message, int statusCode)
    throws IOException {
    Map<String, Object> result = new HashMap<>();
    result.put("success", false);
    result.put("message", message);
    result.put("timestamp", System.currentTimeMillis());

    response.setStatus(statusCode);
    response.getWriter().write(gson.toJson(result));
  }
}
