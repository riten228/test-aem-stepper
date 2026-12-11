package com.riten.test.core.servlets;

import amplexor.belins.utils.FormsConsultantQueryUtil;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceUtil;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.framework.Constants;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.apache.sling.api.servlets.HttpConstants.METHOD_GET;
import static org.apache.sling.api.servlets.ServletResolverConstants.SLING_SERVLET_METHODS;
import static org.apache.sling.api.servlets.ServletResolverConstants.SLING_SERVLET_PATHS;

@Component(
        service = Servlet.class,
        property = {
                SLING_SERVLET_PATHS+"=/bin/forms/consultants",
                SLING_SERVLET_METHODS+"="+METHOD_GET,
                Constants.SERVICE_DESCRIPTION + "=Consultants - This servlet will get the name and kti of all consultants",
                Constants.SERVICE_RANKING + ":Integer=100"
        }
)
public class ConsultantsServlet extends SlingAllMethodsServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConsultantsServlet.class);

    @Override
    protected void doGet(final SlingHttpServletRequest request, final SlingHttpServletResponse response) throws ServletException, IOException {
        List<String> consultants = new ArrayList<>();
        try {
            ResourceResolver resolver = request.getResourceResolver();
            Resource overviewResource = resolver.resolve("/content/data/consulenten");
            if (!ResourceUtil.isNonExistingResource(overviewResource)) {
                consultants = FormsConsultantQueryUtil.getConsultantsByResourceType(overviewResource, "/apps/belins/components/page/sync/consulent");
            }
        } catch (Exception e) {
            LOGGER.error("Getting all consultants failed: {}", e.getMessage());
        }
        Gson gson = new GsonBuilder().create();
        String json = gson.toJson(consultants);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().print(json);
    }
}
