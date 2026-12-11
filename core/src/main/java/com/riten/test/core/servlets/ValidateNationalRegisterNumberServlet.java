package com.riten.test.core.servlets;

import amplexor.belins.services.ValidateNationalRegisterNumberService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.json.JSONException;
import org.json.JSONObject;
import org.osgi.framework.Constants;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.io.PrintWriter;

import static org.apache.sling.api.servlets.HttpConstants.METHOD_GET;
import static org.apache.sling.api.servlets.ServletResolverConstants.*;

@Component(
        service = Servlet.class,
        property = {
                SLING_SERVLET_EXTENSIONS+"=html",
                SLING_SERVLET_METHODS+"="+METHOD_GET,
                SLING_SERVLET_PATHS+"=/bin/forms/nationalNumberCheck",
                Constants.SERVICE_DESCRIPTION + "=Validate National Register Number - This servlet will get the result of the National Register Number validation Webservice",
                Constants.SERVICE_RANKING + ":Integer=100"
        }
)
public class ValidateNationalRegisterNumberServlet extends SlingAllMethodsServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(ValidateNationalRegisterNumberServlet.class);


    @Reference
    private ValidateNationalRegisterNumberService validateNationalRegisterNumberService;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response) throws ServletException, IOException {

        PrintWriter out = response.getWriter();
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String nationalNumber = request.getParameter("nationalnumber");
        String birthDate = request.getParameter("birthdate");

        //get parameter value of National Register Number
        LOGGER.info("ValidateNationalRegisterNumberServlet check for {} with birthdate {}: ", nationalNumber, birthDate);

        //execute validation with service
        boolean isValid = validateNationalRegisterNumberService.validateNationalRegisterNumber(nationalNumber, birthDate);

        String result = null;
        try {
            result = new JSONObject().put("isValid", isValid).toString();
        } catch (JSONException e) {
            LOGGER.error("ValidateNationalRegisterNumberServlet Exception: {}", e.getMessage());
        }

        LOGGER.info("ValidateNationalRegisterNumberServlet result: {}", result);
        out.print(result);
        out.flush();
    }

}

