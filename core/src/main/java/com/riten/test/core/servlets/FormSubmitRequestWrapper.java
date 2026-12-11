package com.riten.test.core.servlets;

import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.wrappers.SlingHttpServletRequestWrapper;

import java.util.*;

public class FormSubmitRequestWrapper extends SlingHttpServletRequestWrapper {

    String language;

    public FormSubmitRequestWrapper(SlingHttpServletRequest request) {
        super(request);
        ResourceResolver resourceResolver = request.getResourceResolver();
        PageManager pageManager = resourceResolver.adaptTo(PageManager.class);
        if (pageManager != null) {
            Page page = pageManager.getContainingPage(request.getResource().getPath());
            if (page != null) {
                language = page.getLanguage(false).getLanguage();
            }
        }
    }

    @Override
    public String getParameter(String name) {
        Map.Entry<String, String[]> languageEntry = getCustomLanguageParam();
        String value;
        if (StringUtils.equals(languageEntry.getKey(), name)) {
            value = languageEntry.getValue()[0];
        } else {
            value = super.getParameter(name);
        }
        return value;
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        Map<String, String[]> customParamMap = new HashMap<>();
        customParamMap.putAll(super.getParameterMap());
        customParamMap.put(getCustomLanguageParam().getKey(), getCustomLanguageParam().getValue());
        return customParamMap;
    }

    @Override
    public Enumeration<String> getParameterNames() {
        return Collections.enumeration(getParameterMap().keySet());
    }

    @Override
    public String[] getParameterValues(final String name) {
        return getParameterMap().get(name);
    }

    private Map.Entry<String, String[]> getCustomLanguageParam() {
        String[] paramValue = {language};
        AbstractMap.SimpleEntry<String, String[]> languageParamEntry = new AbstractMap.SimpleEntry<>("afAcceptLang", paramValue);
        return languageParamEntry;
    }

}
