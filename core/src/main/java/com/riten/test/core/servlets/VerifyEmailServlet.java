package com.riten.test.core.servlets;

import amplexor.belins.services.*;
import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import org.apache.commons.lang3.ArrayUtils;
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
import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.apache.sling.api.servlets.HttpConstants.METHOD_GET;
import static org.apache.sling.api.servlets.ServletResolverConstants.*;

@Component(
        service = Servlet.class,
        property = {
                SLING_SERVLET_EXTENSIONS+"=html",
                SLING_SERVLET_METHODS+"="+METHOD_GET,
                SLING_SERVLET_SELECTORS+"=verifyemail",
                SLING_SERVLET_RESOURCE_TYPES+"=belins/components/responsivePage",
                Constants.SERVICE_DESCRIPTION + "=VerifyEmail - This servlet will get the result of the VerifyEmail Webservice",
                Constants.SERVICE_VENDOR + "=BELINS",
                Constants.SERVICE_RANKING + ":Integer=100"
        }
)
public class VerifyEmailServlet extends SlingAllMethodsServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(VerifyEmailServlet.class);

    private static final String DECRYPTED_PARAMETER = "id";
    private static final String LANG_DUTCH = "2";
    private static final String LANG_FRENCH = "1";
    private static final String RESULT_OK = "01";

    @Reference
    private VerifyEmailConfigurationService verifyEmailConfigurationService;

    @Reference
    private VerifyEmailDecryptionService verifyEmailDecryptionService;

    @Reference
    private VerifyEmailService verifyEmailService;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response) throws ServletException, IOException {
        String decryptedParameter = StringUtils.defaultIfEmpty(
                request.getParameter(DECRYPTED_PARAMETER),
                request.getParameter(DECRYPTED_PARAMETER.toUpperCase())
        );

        LOGGER.debug("decryptedParameter: {}", decryptedParameter);

        String language = getLanguage(request);
        LOGGER.debug("language: {}", language);

        String result = verifyEmailDecryptionService.decrypt(decryptedParameter);
        LOGGER.debug("result: {}", result);

        if (StringUtils.isEmpty(result)) {
            LOGGER.info("Decrypting {} resuluted in an empty string. Redirecting to error", decryptedParameter);
            response.sendRedirect(StringUtils.defaultString(getRedirect("", language), "/") + "?" + result);
            return;
        }

        Map<String, String> parameters = Arrays.stream(StringUtils.defaultString(result).split("&"))
            .filter(StringUtils::isNotEmpty)
            .map(s -> s.split("="))
            .filter(arr -> ArrayUtils.getLength(arr) == 2)
            .collect(Collectors.toMap(
                    arr -> arr[0],
                    arr -> arr[1]
            ));

        String returnCode = verifyEmailService.verifyEmail(parameters.get("psi"), parameters.get("email"));
        LOGGER.debug("returnCode: {}", returnCode);

        String redirect = getRedirect(returnCode, language);
        LOGGER.debug("Verifying email will redirect to {} due to returnCode {}", redirect, returnCode);

        response.sendRedirect(StringUtils.defaultString(redirect, "/") + "?" + result);
    }

    private String getLanguage(SlingHttpServletRequest request) {
        PageManager pageManager = request.getResource().getResourceResolver().adaptTo(PageManager.class);
        Page page = pageManager.getContainingPage(request.getResource());

        if (!Objects.isNull(page)) {
            String language = page.getContentResource().getValueMap().get(com.day.cq.commons.jcr.JcrConstants.JCR_LANGUAGE, String.class);

            if (StringUtils.equalsAnyIgnoreCase(language, "fr")) {
                return LANG_FRENCH;
            }
        }

        return LANG_DUTCH;
    }

    private String getRedirect(String returnCode, String language){
        if (StringUtils.equals(returnCode, RESULT_OK)) {
            if (StringUtils.equals(language, LANG_DUTCH)) {
                return verifyEmailConfigurationService.getSuccessPageDutchPath();
            } else {
                return verifyEmailConfigurationService.getSuccessPageFrenchPath();
            }
        } else {
            if (StringUtils.equals(language, LANG_DUTCH)) {
                return verifyEmailConfigurationService.getErrorPageDutchPath();
            } else {
                return verifyEmailConfigurationService.getErrorPageFrenchPath();
            }
        }
    }
}
