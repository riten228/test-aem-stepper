package com.riten.test.core.servlets;

import amplexor.belins.services.FormsMiddlelayerConfigurationService;
import amplexor.belins.services.insuranceRecommendation.InsuranceItem;
import amplexor.belins.services.insuranceRecommendation.InsuranceRecommendationService;
import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.HttpMethod;
import org.apache.commons.httpclient.NameValuePair;
import org.apache.commons.httpclient.methods.GetMethod;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.framework.Constants;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.regex.Pattern;

import static org.apache.sling.api.servlets.HttpConstants.METHOD_GET;
import static org.apache.sling.api.servlets.ServletResolverConstants.SLING_SERVLET_METHODS;
import static org.apache.sling.api.servlets.ServletResolverConstants.SLING_SERVLET_PATHS;

@Component(
        service = Servlet.class,
        property = {
                SLING_SERVLET_PATHS + "=/bin/forms/insuranceRecommendationPrefill",
                SLING_SERVLET_METHODS + "=" + METHOD_GET,
                Constants.SERVICE_DESCRIPTION + "=Insurance Recommendation Prefill - This servlet will get transaction data (incl. insurance product ids) for the insurance recommendation component",
                Constants.SERVICE_RANKING + ":Integer=100"
        }
)
public class InsuranceRecommendationPrefillServlet extends SlingAllMethodsServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(InsuranceRecommendationPrefillServlet.class);
    private static final String TRANSACTION_KEY = "transactionKey";
    private static final String EVENT_KEY = "eventKey";
    private static final Pattern SAFE_PARAM_PATTERN = Pattern.compile("^[A-Za-z0-9_\\-]{1,128}$");


    @Reference
    private FormsMiddlelayerConfigurationService formsMiddlelayerConfigurationService;

    @Reference
    private InsuranceRecommendationService insuranceRecommendationService;

    private static boolean isValidParam(final String value) {
      return value != null && SAFE_PARAM_PATTERN.matcher(value).matches();
    }

    public static class InsuranceRecommendationResponse {

        private RecommendationGroup company;
        private RecommendationGroup employee;
        private RecommendationGroup yourself;

        public RecommendationGroup getCompany() {
            return company;
        }

        public void setCompany(RecommendationGroup company) {
            this.company = company;
        }

        public RecommendationGroup getEmployee() {
            return employee;
        }

        public void setEmployee(RecommendationGroup employee) {
            this.employee = employee;
        }

        public RecommendationGroup getYourself() {
            return yourself;
        }

        public void setYourself(RecommendationGroup yourself) {
            this.yourself = yourself;
        }
    }

    public static class RecommendationGroup {

        private List<String> obligated;
        private List<String> recommended;
        private List<String> niceToHave;

        private List<InsuranceItem> obligatedProducts;
        private List<InsuranceItem> recommendedProducts;
        private List<InsuranceItem> niceToHaveProducts;

        public List<String> getObligated() {
            return obligated;
        }

        public void setObligated(List<String> obligated) {
            this.obligated = obligated;
        }

        public List<String> getRecommended() {
            return recommended;
        }

        public void setRecommended(List<String> recommended) {
            this.recommended = recommended;
        }

        public List<String> getNiceToHave() {
            return niceToHave;
        }

        public void setNiceToHave(List<String> niceToHave) {
            this.niceToHave = niceToHave;
        }

        public List<InsuranceItem> getObligatedProducts() {
            return obligatedProducts;
        }

        public List<InsuranceItem> getRecommendedProducts() {
            return recommendedProducts;
        }

        public List<InsuranceItem> getNiceToHaveProducts() {
            return niceToHaveProducts;
        }

        public void setObligatedProducts(List<InsuranceItem> obligatedProducts) {
            this.obligatedProducts = obligatedProducts;
        }

        public void setRecommendedProducts(List<InsuranceItem> recommendedProducts) {
            this.recommendedProducts = recommendedProducts;
        }

        public void setNiceToHaveProducts(List<InsuranceItem> niceToHaveProducts) {
            this.niceToHaveProducts = niceToHaveProducts;
        }
    }

    @Override
    protected void doGet(final SlingHttpServletRequest request, final SlingHttpServletResponse response) throws ServletException, IOException {

        if (formsMiddlelayerConfigurationService == null) {
            LOGGER.debug("formsMiddlelayerConfigurationService is null");
            return;
        }

        String generalPrefillPath = formsMiddlelayerConfigurationService.getGeneralPrefillPath();

        LOGGER.debug("generalPrefillPath: {}", generalPrefillPath);

      String transactionKey = request.getParameter(TRANSACTION_KEY);
      String eventKey = request.getParameter(EVENT_KEY);
      if (!isValidParam(transactionKey) || !isValidParam(eventKey)) {
        LOGGER.warn("Invalid {} or {} parameter", TRANSACTION_KEY, EVENT_KEY);
        response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        return;
      }

        HttpClient httpClient = new HttpClient();
        HttpMethod getMethod = new GetMethod(generalPrefillPath);

        NameValuePair[] params = new NameValuePair[]{
          new NameValuePair(TRANSACTION_KEY, request.getParameter(TRANSACTION_KEY)),
          new NameValuePair(EVENT_KEY, eventKey)
        };

        getMethod.setQueryString(params);

        try {

            String responseString;

            if ("test1".equalsIgnoreCase(transactionKey)) {

                LOGGER.info("Using mock insurance recommendation response");

                responseString =
                        "{\n" +
                                "  \"transaction_productKeys\": {\n" +
                                "    \"company\": {\n" +
                                "      \"obligated\": [\"business-fire\", \"autoverzekering\"],\n" +
                                "      \"recommended\": [\"arbeidsongevallenverzekering\", \"business-car\"],\n" +
                                "      \"niceToHave\": [\"business-fire-niceToHave\", \"business-car\"]\n" +
                                "    },\n" +
                                "    \"employee\": {\n" +
                                "      \"obligated\": [\"employee-fire\", \"arbeidsongevallenverzekering\"],\n" +
                                "      \"recommended\": [\"employee-fire\", \"employee-car\"],\n" +
                                "      \"niceToHave\": [\"employee-fire\", \"employee-car\"]\n" +
                                "    },\n" +
                                "    \"yourself\": {\n" +
                                "      \"obligated\": [\"autoverzekering\", \"yourself-car\"],\n" +
                                "      \"recommended\": [\"yourself-fire\", \"yourself-car\"],\n" +
                                "      \"niceToHave\": []\n" +
                                "    }\n" +
                                "  }\n" +
                                "}";

            } else if ("test2".equalsIgnoreCase(transactionKey)) {

                LOGGER.info("Using mock  2 insurance recommendation response");
                responseString =
                        "{\n" +
                                "  \"transaction_productKeys\": {\n" +
                                "    \"company\": {\n" +
                                "      \"obligated\": [\"business-fire\", \"autoverzekering\"],\n" +
                                "      \"recommended\": [\"arbeidsongevallenverzekering\", \"business-car\"],\n" +
                                "      \"niceToHave\": [\"business-fire-niceToHave\", \"business-car\"]\n" +
                                "    },\n" +
                                "    \"employee\": {\n" +
                                "      \"obligated\": [\"employee-fire\", \"arbeidsongevallenverzekering\"],\n" +
                                "      \"recommended\": [\"employee-fire\", \"employee-car\"],\n" +
                                "      \"niceToHave\": [\"employee-fire\", \"employee-car\"]\n" +
                                "    },\n" +
                                "    \"yourself\": {\n" +
                                "      \"obligated\": [],\n" +
                                "      \"recommended\": [\"yourself-fire\", \"yourself-car\"],\n" +
                                "      \"niceToHave\": []\n" +
                                "    }\n" +
                                "  }\n" +
                                "}";
            } else if ("test3".equalsIgnoreCase(transactionKey)) {

                LOGGER.info("Using mock  3 insurance recommendation response");
                responseString =
                        "{\n" +
                                "  \"transaction_productKeys\": {\n" +
                                "    \"company\": {\n" +
                                "      \"obligated\": [],\n" +
                                "      \"recommended\": [\"arbeidsongevallenverzekering\", \"business-car\"],\n" +
                                "      \"niceToHave\": [\"business-fire-niceToHave\", \"business-car\"]\n" +
                                "    },\n" +
                                "    \"employee\": {\n" +
                                "      \"obligated\": [],\n" +
                                "      \"recommended\": [\"employee-fire\", \"employee-car\"],\n" +
                                "      \"niceToHave\": [\"employee-fire\", \"employee-car\"]\n" +
                                "    },\n" +
                                "    \"yourself\": {\n" +
                                "      \"obligated\": [],\n" +
                                "      \"recommended\": [\"yourself-fire\", \"yourself-car\"],\n" +
                                "      \"niceToHave\": []\n" +
                                "    }\n" +
                                "  }\n" +
                                "}";
            } else if ("test4".equalsIgnoreCase(transactionKey)) {

                LOGGER.info("Using mock  3 insurance recommendation response");
                responseString =
                        "{\n" +
                                "  \"transaction_productKeys\": {\n" +
                                "    \"company\": {\n" +
                                "      \"obligated\": [],\n" +
                                "      \"recommended\": [\"arbeidsongevallenverzekering\", \"business-car\"],\n" +
                                "      \"niceToHave\": [\"business-fire-niceToHave\", \"business-car\"]\n" +
                                "    },\n" +
                                "    \"employee\": {\n" +
                                "      \"obligated\": [],\n" +
                                "      \"recommended\": [\"employee-fire\", \"employee-car\"],\n" +
                                "      \"niceToHave\": [\"employee-fire\", \"employee-car\"]\n" +
                                "    },\n" +
                                "    \"yourself\": {\n" +
                                "      \"obligated\": [],\n" +
                                "      \"recommended\": [\"yourself-fire\", \"yourself-car\"],\n" +
                                "      \"niceToHave\": []\n" +
                                "    }\n" +
                                "  }\n" +
                                "}";
            } else {

                int statusCode = httpClient.executeMethod(getMethod);

                if (statusCode != 200) {
                    LOGGER.error("Middleware returned HTTP status {}", statusCode);

                    response.sendError(statusCode);
                    return;
                }

                responseString = getMethod.getResponseBodyAsString();
            }

            LOGGER.debug("responseString: {}", responseString);

            ObjectMapper objectMapper = new ObjectMapper();

            ObjectNode rootNode = (ObjectNode) objectMapper.readTree(responseString);

            String insuranceScanResult =
                    rootNode.get("transaction_insuranceScanResult").asText();

            ObjectNode insuranceScanResultNode =
                    (ObjectNode) objectMapper.readTree(insuranceScanResult);

            InsuranceRecommendationResponse recommendationResponse =
                    objectMapper.treeToValue(
                            insuranceScanResultNode.get("transaction_productKeys"),
                            InsuranceRecommendationResponse.class);

            enrichGroup(recommendationResponse.getCompany(), request);

            enrichGroup(recommendationResponse.getEmployee(), request);

            enrichGroup(recommendationResponse.getYourself(), request);

            insuranceScanResultNode.set(
                    "transaction_productKeys",
                    objectMapper.valueToTree(recommendationResponse));

            rootNode.set("transaction_insuranceScanResult", insuranceScanResultNode);

            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json");

            objectMapper.writeValue(response.getWriter(), rootNode);

        } catch (Exception e) {

            LOGGER.error("Error while retrieving insurance recommendations", e);

            response.sendError(SlingHttpServletResponse.SC_INTERNAL_SERVER_ERROR);

        } finally {
            getMethod.releaseConnection();
        }
    }

    private void enrichGroup(RecommendationGroup group, SlingHttpServletRequest request) {

        if (group == null) {
            return;
        }

        String languageCode = getLanguageCode(request);

        group.setObligatedProducts(insuranceRecommendationService.getProductsByKeys(request.getResourceResolver(), group.getObligated(), languageCode));
        group.setRecommendedProducts(insuranceRecommendationService.getProductsByKeys(request.getResourceResolver(), group.getRecommended(), languageCode));
        group.setNiceToHaveProducts(insuranceRecommendationService.getProductsByKeys(request.getResourceResolver(), group.getNiceToHave(), languageCode));
    }

    private String getLanguageCode(SlingHttpServletRequest request) {

        String refererPath = getPathFromReferer(request.getHeader("Referer"));

        if (refererPath == null) {
            return null;
        }

        PageManager pageManager = request.getResourceResolver().adaptTo(PageManager.class);

        if (pageManager == null) {
            return null;
        }

        Page currentPage = pageManager.getContainingPage(refererPath);

        if (currentPage == null) {
            return null;
        }

        return currentPage.getLanguage(false).getLanguage();
    }

    private String getPathFromReferer(String referer) {

        if (StringUtils.isBlank(referer)) {
            return null;
        }

        try {

            String path = new URI(referer).getPath();

            if (StringUtils.isBlank(path)) {
                return null;
            }

            int dotIndex = path.indexOf('.', path.lastIndexOf('/'));

            return dotIndex > -1 ? path.substring(0, dotIndex) : path;

        } catch (URISyntaxException e) {

            LOGGER.debug("Could not parse Referer header '{}'", referer, e);

            return null;
        }
    }
}
