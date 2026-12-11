package com.riten.test.core.servlets;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;


@Component(
        service = {Servlet.class},
        immediate = true,
        property = {
                "sling.servlet.paths=/bin/forms/leadsForConsultantDropdownFill",
                "sling.servlet.methods=POST"
        }
)
public class FillLeadsForConsultantDropdownServlet extends SlingAllMethodsServlet {
    public static final int SERVICE_RANKING = 100;
    private static final Logger LOGGER = LoggerFactory.getLogger(FillLeadsForConsultantDropdownServlet.class);

    protected void doPost(SlingHttpServletRequest request,
                          final SlingHttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        LOGGER.info("AEM leadsForConsultantDropdownFill starts");
        try {
            JSONArray jsonArrayOutput = new JSONArray();
            String leads = request.getParameter("leads");
            String pageLanguage = request.getParameter("pageLanguage");
            if (StringUtils.isNotBlank(leads)) {
                JSONArray jsonArray = new JSONArray(leads);
                for (int index = 0; index < jsonArray.length(); index++) {
                    JSONObject object = (JSONObject) jsonArray.get(index);

                    String leadIndex = "";
                    String firstName = "";
                    String lastName = "";
                    String productDescription = "";
                    String submittedTimestamp = "";

                    if(object.has("LeadIndex") && object.has("profile_firstName") && object.has("profile_lastName") && object.has("transaction_submittedTimestamp") ) {
                        leadIndex = (String)object.get("LeadIndex");
                        firstName = (String)object.get("profile_firstName");
                        lastName = (String)object.get("profile_lastName");
                        submittedTimestamp = (String)object.get("transaction_submittedTimestamp");

                        submittedTimestamp = submittedTimestamp.substring(0, StringUtils.ordinalIndexOf(submittedTimestamp, ":", 2));

                        if (object.get("product_descriptionFr") !=null && object.get("product_descriptionNl") !=null ) {
                            if (pageLanguage != null) {
                                productDescription = (pageLanguage.equals("fr")) ? (String)object.get("product_descriptionFr") : (String)object.get("product_descriptionNl");
                            }
                        }
                        jsonArrayOutput.put(leadIndex + "=" + productDescription + " " + firstName + " " + lastName + " " + submittedTimestamp );
                    }
                }
            }

            response.setContentType("application/json");
            response.getWriter().write(jsonArrayOutput.toString());
            LOGGER.info("AEM leadsForConsultantDropdownFill end");
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }
}


