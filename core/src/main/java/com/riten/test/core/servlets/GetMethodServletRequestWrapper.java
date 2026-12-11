package com.riten.test.core.servlets;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.wrappers.SlingHttpServletRequestWrapper;

import static org.apache.sling.api.servlets.HttpConstants.METHOD_GET;

public class GetMethodServletRequestWrapper extends SlingHttpServletRequestWrapper {

    public GetMethodServletRequestWrapper(SlingHttpServletRequest request) {
        super(request);
    }

    @Override
    public String getMethod() {
        return METHOD_GET;
    }
}
