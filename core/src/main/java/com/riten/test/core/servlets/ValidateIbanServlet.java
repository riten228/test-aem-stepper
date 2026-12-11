package com.riten.test.core.servlets;

import amplexor.belins.services.ValidateIbanService;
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
                SLING_SERVLET_PATHS+"=/bin/forms/ibancheck",
                Constants.SERVICE_DESCRIPTION + "=Validate IBAN - This servlet will get the result of the IBAN validation Webservice",
                Constants.SERVICE_RANKING + ":Integer=100"
        }
)
public class ValidateIbanServlet extends SlingAllMethodsServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(ValidateIbanServlet.class);


    @Reference
    private ValidateIbanService validateIbanService;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response) throws ServletException, IOException {

        PrintWriter out = response.getWriter();
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String iban = request.getParameter("IBAN");

        //get parameter value of iban
        LOGGER.info("ValidateIbanServlet check with: {} ", iban);

        //execute validation with service
        boolean isValid = validateIbanService.validateIban(iban);

        String result = null;
        try {
            result = new JSONObject().put("isValid", isValid).toString();
        } catch (JSONException e) {
            LOGGER.error("ValidateIbanServlet Exception: {}", e);
        }


        LOGGER.info("ValidateIbanServlet result: {} ", result);
        out.print(result);
        out.flush();
    }

}

