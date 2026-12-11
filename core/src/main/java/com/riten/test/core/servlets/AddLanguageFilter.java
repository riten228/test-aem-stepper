package com.riten.test.core.servlets;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.engine.EngineConstants;
import org.osgi.framework.Constants;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.*;
import java.io.IOException;

@Component(service = Filter.class, immediate = true, property = {
        EngineConstants.SLING_FILTER_SCOPE + "=" + EngineConstants.FILTER_SCOPE_REQUEST,
        Constants.SERVICE_RANKING + ":Integer=3000",
        EngineConstants.SLING_FILTER_PATTERN + "=/content/(belins-test-site|dvv-site)/*.*"
})

public class AddLanguageFilter implements Filter {
    private static final Logger LOGGER = LoggerFactory.getLogger(AddLanguageFilter.class);

    @Override
    public void init(FilterConfig filterConfig) throws ServletException { }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        LOGGER.debug("AddLanguageFilter filter triggering");
        final SlingHttpServletResponse slingResponse = (SlingHttpServletResponse) response;
        final SlingHttpServletRequest slingRequest = (SlingHttpServletRequest) request;
        FormSubmitRequestWrapper wrappedRequest = new FormSubmitRequestWrapper(slingRequest);
        chain.doFilter(wrappedRequest, slingResponse);
    }

    @Override
    public void destroy() { }
}
