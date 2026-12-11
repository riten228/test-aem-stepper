package com.riten.test.core.servlets;

import com.day.cq.commons.servlets.NonExistingResourceServlet;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.framework.Constants;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.RequestDispatcher;
import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;

import static org.apache.sling.api.servlets.HttpConstants.METHOD_POST;
import static org.apache.sling.api.servlets.ServletResolverConstants.*;

@Component(
        service = {Servlet.class, NonExistingResourceServlet.class},
        property = {
                SLING_SERVLET_EXTENSIONS+"=html",
                SLING_SERVLET_SELECTORS+"=next",
                SLING_SERVLET_METHODS+"="+METHOD_POST,
                SLING_SERVLET_RESOURCE_TYPES+"=sling/servlet/default",
                Constants.SERVICE_DESCRIPTION + "=Belins Selligent Processing Servlet",
                Constants.SERVICE_RANKING + ":Integer=100"
        }
)
public class SelligentPostProcessingServlet extends SlingAllMethodsServlet implements NonExistingResourceServlet {

    private static final Logger LOG = LoggerFactory.getLogger(SelligentPostProcessingServlet.class);

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response) throws ServletException, IOException {
        LOG.info("Serving selligent request: {}", request.getRequestURI());
        RequestDispatcher dispatcher = request.getRequestDispatcher(request.getResource());
        LOG.info("Served: {}. Forwarding to same url without selligent selectors", request.getRequestURI());
        GetMethodServletRequestWrapper newRequest = new GetMethodServletRequestWrapper(request);
        dispatcher.forward(newRequest, response);
    }

    @Override
    public boolean accepts(SlingHttpServletRequest slingHttpServletRequest) {
        String requestURI = slingHttpServletRequest.getRequestURI();
        LOG.debug("requestURI: {}", requestURI);
        return StringUtils.isNotBlank(requestURI) && requestURI.endsWith("next.html");
    }
}
