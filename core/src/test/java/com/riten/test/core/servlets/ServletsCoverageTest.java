package com.riten.test.core.servlets;

import amplexor.belins.services.FormsMiddlelayerConfigurationService;
import amplexor.belins.services.PropertyMigrationService;
import amplexor.belins.services.ValidateIbanService;
import amplexor.belins.services.ValidateNationalRegisterNumberService;
import amplexor.belins.services.VerifyEmailConfigurationService;
import amplexor.belins.services.VerifyEmailDecryptionService;
import amplexor.belins.services.VerifyEmailService;
import amplexor.belins.services.calculator.DynamicBikePriceCalculator;
import amplexor.belins.services.calculator.DynamicCocoonPriceCalculator;
import amplexor.belins.services.calculator.DynamicMotoPriceCalculator;
import amplexor.belins.utils.MigrationValueMap;
import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import com.riten.test.core.servlets.InsuranceRecommendationPrefillServlet.InsuranceRecommendationResponse;
import com.riten.test.core.servlets.InsuranceRecommendationPrefillServlet.RecommendationGroup;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.request.RequestParameterMap;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ServletsCoverageTest {

    @Test
    void addLanguageFilterWrapsRequestAndDelegates() throws Exception {
        SlingHttpServletRequest request = request();
        ResourceResolver resolver = mock(ResourceResolver.class);
        when(request.getResourceResolver()).thenReturn(resolver);
        when(resolver.adaptTo(PageManager.class)).thenReturn(null);
        SlingHttpServletResponse response = mock(SlingHttpServletResponse.class);
        AddLanguageFilter filter = new AddLanguageFilter();
        filter.init(mock(FilterConfig.class));
        SlingHttpServletRequest[] forwarded = new SlingHttpServletRequest[1];

        filter.doFilter(request, response, (wrapped, ignored) -> forwarded[0] = (SlingHttpServletRequest) wrapped);
        filter.destroy();

        assertTrue(forwarded[0] instanceof FormSubmitRequestWrapper);
        assertNull(forwarded[0].getParameter("afAcceptLang"));
    }

    @Test
    void autoSaveServletDoesNothingWithoutConfiguration() throws Exception {
        AutoSaveServlet servlet = new AutoSaveServlet();
        servlet.doPost(request(), mock(SlingHttpServletResponse.class));
    }

    @Test
    void creditCalculationServletDoesNothingWithoutConfiguration() throws Exception {
        CSCalculationServlet servlet = new CSCalculationServlet();
        servlet.doGet(request(), mock(SlingHttpServletResponse.class));
    }

    @Test
    void submittedInscriptionServletDoesNothingWithoutConfiguration() throws Exception {
        CheckAlreadySubmittedInscriptionServlet servlet = new CheckAlreadySubmittedInscriptionServlet();
        servlet.doPost(request(), mock(SlingHttpServletResponse.class));
    }

    @Test
    void submittedServletDoesNothingWithoutConfiguration() throws Exception {
        CheckAlreadySubmittedServlet servlet = new CheckAlreadySubmittedServlet();
        servlet.doPost(request(), mock(SlingHttpServletResponse.class));
    }

    @Test
    void commercialMailServletDoesNothingWithoutConfiguration() throws Exception {
        CommercialMailServlet servlet = new CommercialMailServlet();
        servlet.doGet(request(), mock(SlingHttpServletResponse.class));
    }

    @Test
    void configuredHttpForwardersReturnTheMiddlelayerResponse() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger callCount = new AtomicInteger();
        AtomicReference<String> lastRequestBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            callCount.incrementAndGet();
            try (InputStream input = exchange.getRequestBody();
                 ByteArrayOutputStream body = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    body.write(buffer, 0, read);
                }
                lastRequestBody.set(new String(body.toByteArray(), StandardCharsets.UTF_8));
            }
            byte[] result = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, result.length);
            try (java.io.OutputStream output = exchange.getResponseBody()) {
                output.write(result);
            }
        });
        server.start();
        try {
            String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
            FormsMiddlelayerConfigurationService configuration =
                    mock(FormsMiddlelayerConfigurationService.class);
            when(configuration.getAutoSavePath()).thenReturn(endpoint);
            when(configuration.getCsCalculationPath()).thenReturn(endpoint);
            when(configuration.getCheckAlreadySubmittedInscriptionPath()).thenReturn(endpoint);
            when(configuration.getCheckAlreadySubmittedPath()).thenReturn(endpoint);
            when(configuration.getCommercialMailPath()).thenReturn(endpoint);
            when(configuration.getExternalPrefillPath()).thenReturn(endpoint);
            when(configuration.getGeneralPrefillPath()).thenReturn(endpoint);

            AutoSaveServlet autoSave = new AutoSaveServlet();
            inject(autoSave, "formsMiddlelayerConfigurationService", configuration);
            ResponseFixture autoSaveResponse = response();
            autoSave.doPost(request("dataXml", "<data/>", "transactionPKey", "txn-1"),
                    autoSaveResponse.response);
            assertEquals("{\"ok\":true}", autoSaveResponse.body());
            assertEquals("<data/>", new JSONObject(lastRequestBody.get()).getString("dataXml"));
            assertEquals("txn-1", new JSONObject(lastRequestBody.get()).getString("transactionPKey"));

            CSCalculationServlet calculation = new CSCalculationServlet();
            inject(calculation, "formsMiddlelayerConfigurationService", configuration);
            ResponseFixture calculationResponse = response();
            calculation.doGet(request("typeLoan", "home", "amountLoan", "100", "durationLoan", "10"),
                    calculationResponse.response);
            assertEquals("{\"ok\":true}", calculationResponse.body());

            CheckAlreadySubmittedInscriptionServlet inscription = new CheckAlreadySubmittedInscriptionServlet();
            inject(inscription, "formsMiddlelayerConfigurationService", configuration);
            ResponseFixture inscriptionResponse = response();
            inscription.doPost(request("dataXml", "<data/>", "transactionKey", "txn-2", "eventKey", "event-2"),
                    inscriptionResponse.response);
            assertEquals("{\"ok\":true}", inscriptionResponse.body());

            CheckAlreadySubmittedServlet submitted = new CheckAlreadySubmittedServlet();
            inject(submitted, "formsMiddlelayerConfigurationService", configuration);
            ResponseFixture submittedResponse = response();
            submitted.doPost(request("dataXml", "<data/>", "transactionPKey", "txn-3"),
                    submittedResponse.response);
            assertEquals("{\"ok\":true}", submittedResponse.body());

            CommercialMailServlet commercialMail = new CommercialMailServlet();
            inject(commercialMail, "formsMiddlelayerConfigurationService", configuration);
            ResponseFixture commercialMailResponse = response();
            commercialMail.doGet(request("campaignKey", "campaign-1"), commercialMailResponse.response);
            assertEquals("{\"ok\":true}", commercialMailResponse.body());

            ExternalPrefillServlet externalPrefill = new ExternalPrefillServlet();
            inject(externalPrefill, "formsMiddlelayerConfigurationService", configuration);
            ResponseFixture externalPrefillResponse = response();
            externalPrefill.doGet(request("leadID", "lead-1"), externalPrefillResponse.response);
            assertEquals("{\"ok\":true}", externalPrefillResponse.body());

            GeneralPrefillServlet generalPrefill = new GeneralPrefillServlet();
            inject(generalPrefill, "formsMiddlelayerConfigurationService", configuration);
            ResponseFixture generalPrefillResponse = response();
            generalPrefill.doGet(request("transactionKey", "txn_4", "eventKey", "event_4"),
                    generalPrefillResponse.response);
            assertEquals("{\"ok\":true}", generalPrefillResponse.body());
            assertEquals(7, callCount.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void consultantsServletReturnsEmptyArrayForMissingRoot() throws Exception {
        SlingHttpServletRequest request = request();
        ResourceResolver resolver = mock(ResourceResolver.class);
        when(request.getResourceResolver()).thenReturn(resolver);
        when(resolver.resolve("/content/data/consulenten")).thenReturn(null);
        ResponseFixture response = response();

        new ConsultantsServlet().doGet(request, response.response);

        assertEquals("[]", response.body());
        verify(response.response).setCharacterEncoding("UTF-8");
    }

    @Test
    void cpdbServletRejectsNonHttpsEndpoint() throws Exception {
        FormsMiddlelayerConfigurationService configuration = mock(FormsMiddlelayerConfigurationService.class);
        when(configuration.getCpdbPath()).thenReturn("http://example.test/search");
        CpdbPersonServlet servlet = new CpdbPersonServlet();
        inject(servlet, "formsMiddlelayerConfigurationService", configuration);
        SlingHttpServletResponse response = mock(SlingHttpServletResponse.class);

        servlet.doGet(request(), response);

        verify(response).sendError(SlingHttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void dynamicPriceServletCalculatesBikeMotoAndCocoon() throws Exception {
        DynamicBikePriceCalculator bike = mock(DynamicBikePriceCalculator.class);
        DynamicMotoPriceCalculator moto = mock(DynamicMotoPriceCalculator.class);
        DynamicCocoonPriceCalculator cocoon = mock(DynamicCocoonPriceCalculator.class);
        DynamicPriceCalculationServlet servlet = new DynamicPriceCalculationServlet();
        inject(servlet, "calculator", bike);
        inject(servlet, "calculatorMoto", moto);
        inject(servlet, "calculatorCocoon", cocoon);

        SlingHttpServletRequest bikeRequest = request("product", "bike-city", "bikePrice", "1000",
                "bikeType", "electric", "postalCode", "1000", "discountPercentage", "10");
        ResponseFixture bikeResponse = response();
        servlet.doGet(bikeRequest, bikeResponse.response);
        verify(bike).calculateBikePrice(eq("city"), any(), eq("1000"), eq("electric"), eq("1000"));
        assertEquals("null", bikeResponse.body());

        SlingHttpServletRequest motoRequest = request("product", "moto-road", "amountOfCc", "500");
        ResponseFixture motoResponse = response();
        servlet.doGet(motoRequest, motoResponse.response);
        verify(moto).calculateMotoPrice(eq("moto-road"), any(), eq(500));

        SlingHttpServletRequest cocoonRequest = request("product", "cocoon-home", "price", "25.50",
                "age", "30", "discountAge", "65");
        ResponseFixture cocoonResponse = response();
        servlet.doGet(cocoonRequest, cocoonResponse.response);
        verify(cocoon).calculateCocoonPrice(any(), eq(new java.math.BigDecimal("25.50")), eq(65), eq(30));
    }

    @Test
    void dynamicPriceServletRejectsUnknownAndMalformedProducts() throws Exception {
        DynamicPriceCalculationServlet servlet = new DynamicPriceCalculationServlet();
        for (String product : Arrays.asList(null, "boat", "bike-")) {
            ResponseFixture response = response();
            servlet.doGet(request("product", product), response.response);
            verify(response.response).sendError(SlingHttpServletResponse.SC_BAD_REQUEST);
        }
    }

    @Test
    void externalPrefillServletDoesNothingWithoutConfiguration() throws Exception {
        new ExternalPrefillServlet().doGet(request(), mock(SlingHttpServletResponse.class));
    }

    @Test
    void leadsDropdownFormatsValidEntriesAndIgnoresIncompleteEntries() throws Exception {
        String leads = "[{\"LeadIndex\":\"42\",\"profile_firstName\":\"Ada\",\"profile_lastName\":\"Lovelace\","
                + "\"transaction_submittedTimestamp\":\"2024-06-07T08:09:10\","
                + "\"product_descriptionFr\":\"Assurance\",\"product_descriptionNl\":\"Verzekering\"},"
                + "{\"LeadIndex\":\"43\"}]";
        ResponseFixture response = response();

        new FillLeadsForConsultantDropdownServlet().doPost(
                request("leads", leads, "pageLanguage", "fr"), response.response);

        JSONArray result = new JSONArray(response.body());
        assertEquals(1, result.length());
        assertEquals("42=Assurance Ada Lovelace 2024-06-07T08:09", result.getString(0));
        verify(response.response).setHeader("Access-Control-Allow-Origin", "*");
    }

    @Test
    void formSubmissionFiltersInternalFieldsAndReturnsSuccess() throws Exception {
        ResponseFixture response = response();
        SlingHttpServletRequest request = request("formId", "contact", "formTitle", "Contact",
                "name", "Ada", "jcr:title", "ignored", "_csrf", "ignored", "tag", "one", "tag", "two");

        new FormSubmissionServlet().doPost(request, response.response);

        JSONObject json = new JSONObject(response.body());
        assertTrue(json.getBoolean("success"));
        JSONObject data = json.getJSONObject("data");
        assertEquals("Ada", data.getString("name"));
        assertFalse(data.has("jcr:title"));
        assertFalse(data.has("_csrf"));
        assertEquals(2, data.getJSONArray("tag").length());
    }

    @Test
    void formSubmissionRejectsEmptyData() throws Exception {
        ResponseFixture response = response();

        new FormSubmissionServlet().doPost(request(), response.response);

        JSONObject json = new JSONObject(response.body());
        assertFalse(json.getBoolean("success"));
        assertTrue(json.getLong("timestamp") > 0);
        verify(response.response).setStatus(SlingHttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    void formSubmitWrapperAddsPageLanguageToAllParameterViews() throws Exception {
        SlingHttpServletRequest request = request("name", "Ada");
        ResourceResolver resolver = mock(ResourceResolver.class);
        PageManager pageManager = mock(PageManager.class);
        Resource resource = mock(Resource.class);
        Page page = mock(Page.class);
        when(request.getResourceResolver()).thenReturn(resolver);
        when(request.getResource()).thenReturn(resource);
        when(resource.getPath()).thenReturn("/content/site/fr/page");
        when(resolver.adaptTo(PageManager.class)).thenReturn(pageManager);
        when(pageManager.getContainingPage("/content/site/fr/page")).thenReturn(page);
        when(page.getLanguage(false)).thenReturn(Locale.FRENCH);

        FormSubmitRequestWrapper wrapper = new FormSubmitRequestWrapper(request);

        assertEquals("fr", wrapper.getParameter("afAcceptLang"));
        assertArrayEquals(new String[]{"fr"}, wrapper.getParameterValues("afAcceptLang"));
        assertEquals("fr", wrapper.getParameterMap().get("afAcceptLang")[0]);
        assertTrue(java.util.Collections.list(wrapper.getParameterNames()).contains("afAcceptLang"));
        assertEquals("Ada", wrapper.getParameter("name"));
    }

    @Test
    void formValidationHandlesEmailAndBlankValues() throws Exception {
        FormValidationServlet servlet = new FormValidationServlet();
        String[][] cases = {
                {"email", "ada@example.org", "true"},
                {"email", "not-an-email", "false"},
                {"phone", "+1 (555) 123-4567", "true"},
                {"tel", "123", "false"},
                {"number", "42.5", "true"},
                {"number", "not-a-number", "false"},
                {"url", "https://example.org", "true"},
                {"url", "not a url", "false"},
                {"date", "2024-12-31", "true"},
                {"date", "31-12-2024", "false"},
                {"text", "hello", "true"},
                {"text", "   ", "false"}
        };
        for (String[] testCase : cases) {
            ResponseFixture response = response();
            servlet.doPost(request("fieldName", "value", "fieldValue", testCase[1], "fieldType", testCase[0]),
                    response.response);
            assertEquals(Boolean.parseBoolean(testCase[2]), new JSONObject(response.body()).getBoolean("valid"),
                    testCase[0] + " validation for " + testCase[1]);
        }
    }

    @Test
    void formsActionBlocksHtmlInSubmittedData() throws Exception {
        FormsMiddlelayerConfigurationService configuration = mock(FormsMiddlelayerConfigurationService.class);
        when(configuration.getErrorPagePath()).thenReturn("/content/errors/{0}");
        FormsActionServlet servlet = new FormsActionServlet();
        inject(servlet, "formsMiddlelayerConfigurationService", configuration);
        SlingHttpServletResponse response = mock(SlingHttpServletResponse.class);

        servlet.doPost(request("type", "submit", "jcr:data",
                "<data><field><script>alert(1)</script></field></data>"), response);

        verify(response).sendRedirect("/content/errors/nl");
    }

    @Test
    void generalPrefillRejectsInvalidKeys() throws Exception {
        FormsMiddlelayerConfigurationService configuration = mock(FormsMiddlelayerConfigurationService.class);
        when(configuration.getGeneralPrefillPath()).thenReturn("https://forms.example.test/prefill");
        GeneralPrefillServlet servlet = new GeneralPrefillServlet();
        inject(servlet, "formsMiddlelayerConfigurationService", configuration);
        SlingHttpServletResponse response = mock(SlingHttpServletResponse.class);

        servlet.doGet(request("transactionKey", "../bad", "eventKey", "event_1"), response);

        verify(response).sendError(SlingHttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    void getMethodWrapperAlwaysUsesGet() {
        SlingHttpServletRequest original = request();
        assertEquals("GET", new GetMethodServletRequestWrapper(original).getMethod());
    }

    @Test
    void insuranceRecommendationValidatesKeysAndResponseModelsExposeProperties() throws Exception {
        FormsMiddlelayerConfigurationService configuration = mock(FormsMiddlelayerConfigurationService.class);
        when(configuration.getGeneralPrefillPath()).thenReturn("https://forms.example.test/prefill");
        InsuranceRecommendationPrefillServlet servlet = new InsuranceRecommendationPrefillServlet();
        inject(servlet, "formsMiddlelayerConfigurationService", configuration);
        SlingHttpServletResponse response = mock(SlingHttpServletResponse.class);
        servlet.doGet(request("transactionKey", "bad/key", "eventKey", "event_1"), response);
        verify(response).sendError(SlingHttpServletResponse.SC_BAD_REQUEST);

        RecommendationGroup group = new RecommendationGroup();
        List<String> keys = Arrays.asList("fire");
        group.setObligated(keys);
        group.setRecommended(keys);
        group.setNiceToHave(keys);
        assertEquals(keys, group.getObligated());
        assertEquals(keys, group.getRecommended());
        assertEquals(keys, group.getNiceToHave());
        InsuranceRecommendationResponse model = new InsuranceRecommendationResponse();
        model.setCompany(group);
        model.setEmployee(group);
        model.setYourself(group);
        assertSame(group, model.getCompany());
        assertSame(group, model.getEmployee());
        assertSame(group, model.getYourself());
    }

    @Test
    void leadsPrefillRejectsUntrustedConfiguredEndpoint() throws Exception {
        FormsMiddlelayerConfigurationService configuration = mock(FormsMiddlelayerConfigurationService.class);
        when(configuration.getLeadsForConsultantPrefillPath()).thenReturn("http://dvv.be/leads");
        LeadsForConsultantPrefillServlet servlet = new LeadsForConsultantPrefillServlet();
        inject(servlet, "formsMiddlelayerConfigurationService", configuration);
        ResponseFixture response = response();

        servlet.doGet(request(), response.response);

        assertEquals(SlingHttpServletResponse.SC_BAD_REQUEST, response.response.getStatus());
        assertTrue(new JSONObject(response.body()).has("error"));
    }

    @Test
    void propertyMigrationShowsInstructionsWithoutParameters() throws Exception {
        PropertyMigrationServlet servlet = new PropertyMigrationServlet();
        inject(servlet, "propertyMigrationService", mock(PropertyMigrationService.class));
        ResponseFixture response = response();
        SlingHttpServletRequest request = request();

        servlet.doGet(request, response.response);

        assertTrue(response.body().contains("ALWAYS RUN DRYRUN FIRST"));
    }

    @Test
    void propertyMigrationDelegatesValidRegularMigration() throws Exception {
        PropertyMigrationService service = mock(PropertyMigrationService.class);
        PropertyMigrationServlet servlet = new PropertyMigrationServlet();
        inject(servlet, "propertyMigrationService", service);
        SlingHttpServletRequest request = request("path", "/content/site", "parameter", "cq:designPath",
                "oldProperty", "/etc/designs/old", "newProperty", "/etc/designs/new");
        RequestParameterMap requestParameters = mock(RequestParameterMap.class);
        when(requestParameters.containsKey(anyString())).thenReturn(false);
        when(request.getRequestParameterMap()).thenReturn(requestParameters);
        ResourceResolver resolver = mock(ResourceResolver.class);
        when(request.getResourceResolver()).thenReturn(resolver);
        ResponseFixture response = response();

        servlet.doGet(request, response.response);

        verify(service).migrateProperties(eq(resolver), any(MigrationValueMap.class), any(StringBuilder.class));
        assertTrue(response.body().contains("Starting script to migrate properties."));
    }

    @Test
    void selligentServletAcceptsOnlyNextHtmlAndForwardsAsGet() throws Exception {
        SelligentPostProcessingServlet servlet = new SelligentPostProcessingServlet();
        SlingHttpServletRequest request = request();
        when(request.getRequestURI()).thenReturn("/content/page.next.html");
        assertTrue(servlet.accepts(request));
        when(request.getRequestURI()).thenReturn("/content/page.html");
        assertFalse(servlet.accepts(request));

        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher(any(Resource.class))).thenReturn(dispatcher);
        when(request.getResource()).thenReturn(mock(Resource.class));
        servlet.doPost(request, mock(SlingHttpServletResponse.class));
        org.mockito.ArgumentCaptor<SlingHttpServletRequest> forwarded =
                org.mockito.ArgumentCaptor.forClass(SlingHttpServletRequest.class);
        verify(dispatcher).forward(forwarded.capture(), any(SlingHttpServletResponse.class));
        assertEquals("GET", forwarded.getValue().getMethod());
    }

    @Test
    void ibanServletReturnsValidationResult() throws Exception {
        ValidateIbanService service = mock(ValidateIbanService.class);
        when(service.validateIban("BE123")).thenReturn(true);
        ValidateIbanServlet servlet = new ValidateIbanServlet();
        inject(servlet, "validateIbanService", service);
        ResponseFixture response = response();

        servlet.doGet(request("IBAN", "BE123"), response.response);

        assertTrue(new JSONObject(response.body()).getBoolean("isValid"));
        verify(service).validateIban("BE123");
    }

    @Test
    void nationalNumberServletReturnsValidationResult() throws Exception {
        ValidateNationalRegisterNumberService service = mock(ValidateNationalRegisterNumberService.class);
        when(service.validateNationalRegisterNumber("123", "2000-01-01")).thenReturn(false);
        ValidateNationalRegisterNumberServlet servlet = new ValidateNationalRegisterNumberServlet();
        inject(servlet, "validateNationalRegisterNumberService", service);
        ResponseFixture response = response();

        servlet.doGet(request("nationalnumber", "123", "birthdate", "2000-01-01"), response.response);

        assertFalse(new JSONObject(response.body()).getBoolean("isValid"));
        verify(service).validateNationalRegisterNumber("123", "2000-01-01");
    }

    @Test
    void verifyEmailRedirectsWhenDecryptionFails() throws Exception {
        VerifyEmailDecryptionService decryption = mock(VerifyEmailDecryptionService.class);
        VerifyEmailConfigurationService configuration = mock(VerifyEmailConfigurationService.class);
        when(decryption.decrypt("invalid")).thenReturn("");
        when(configuration.getErrorPageDutchPath()).thenReturn("/email/error/nl");
        VerifyEmailServlet servlet = new VerifyEmailServlet();
        inject(servlet, "verifyEmailDecryptionService", decryption);
        inject(servlet, "verifyEmailConfigurationService", configuration);

        SlingHttpServletRequest request = request("id", "invalid");
        Resource resource = mock(Resource.class);
        ResourceResolver resolver = mock(ResourceResolver.class);
        PageManager pageManager = mock(PageManager.class);
        when(request.getResource()).thenReturn(resource);
        when(resource.getResourceResolver()).thenReturn(resolver);
        when(resolver.adaptTo(PageManager.class)).thenReturn(pageManager);
        when(pageManager.getContainingPage(resource)).thenReturn(null);
        SlingHttpServletResponse response = mock(SlingHttpServletResponse.class);

        servlet.doGet(request, response);

        verify(response).sendRedirect("/email/error/nl?");
    }

    private static SlingHttpServletRequest request(String... values) {
        Map<String, String[]> parameters = new HashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            String[] current = parameters.get(values[i]);
            if (current == null) {
                parameters.put(values[i], new String[]{values[i + 1]});
            } else {
                String[] extended = Arrays.copyOf(current, current.length + 1);
                extended[current.length] = values[i + 1];
                parameters.put(values[i], extended);
            }
        }
        SlingHttpServletRequest request = mock(SlingHttpServletRequest.class);
        when(request.getParameter(anyString())).thenAnswer(invocation -> {
            String[] result = parameters.get(invocation.getArgument(0));
            return result == null || result.length == 0 ? null : result[0];
        });
        when(request.getParameterMap()).thenReturn(parameters);
        return request;
    }

    private static void inject(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static ResponseFixture response() throws IOException {
        SlingHttpServletResponse response = mock(SlingHttpServletResponse.class);
        StringWriter writer = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(writer));
        return new ResponseFixture(response, writer);
    }

    private static final class ResponseFixture {
        private final SlingHttpServletResponse response;
        private final StringWriter writer;

        private ResponseFixture(SlingHttpServletResponse response, StringWriter writer) {
            this.response = response;
            this.writer = writer;
        }

        private String body() {
            return writer.toString();
        }
    }
}
