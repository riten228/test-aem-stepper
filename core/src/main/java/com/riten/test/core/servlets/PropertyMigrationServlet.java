package com.riten.test.core.servlets;


import amplexor.belins.services.PropertyMigrationService;
import amplexor.belins.utils.MigrationValueMap;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.request.RequestParameterMap;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.servlets.SlingSafeMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.io.PrintWriter;

import static org.apache.sling.api.servlets.HttpConstants.METHOD_GET;
import static org.apache.sling.api.servlets.ServletResolverConstants.SLING_SERVLET_METHODS;
import static org.apache.sling.api.servlets.ServletResolverConstants.SLING_SERVLET_PATHS;

@Component(
        immediate = true,
        service = Servlet.class,
        property = {
                SLING_SERVLET_PATHS+"=/services/property/migration",
                SLING_SERVLET_METHODS+"="+METHOD_GET,
                "adaptables=org.apache.sling.api.SlingHttpServletRequest"
        })
public class PropertyMigrationServlet extends SlingSafeMethodsServlet {
    private static final Logger LOGGER = LoggerFactory.getLogger(PropertyMigrationServlet.class);

    private static final String JSON_HEADER = "application/json";
    private static final String PARAMETER = "parameter";
    private static final String PATH = "path";
    private static final String OLD_PROPERTY = "oldProperty";
    private static final String NEW_PROPERTY = "newProperty";
    private static final String REPLACE_OLD = "replaceOld";
    private static final String REPLACE_NEW = "replaceNew";
    private static final String MIGRATE = "migrate";
    private static final String DRY_RUN = "isDryRun";

    @Reference
    private PropertyMigrationService propertyMigrationService;

    @Override
    protected void doGet(final SlingHttpServletRequest request, final SlingHttpServletResponse response) throws ServletException, IOException {

        try (PrintWriter writer = response.getWriter()) {

            StringBuilder sb = new StringBuilder();
            response.setContentType(JSON_HEADER);

            if (request.getParameterMap().isEmpty()) {
                writeInformation(writer, sb);
                return;
            }

            sb.append("Starting script to migrate properties.\n\n");

            RequestParameterMap parameterMap = request.getRequestParameterMap();
            boolean isDryRun = parameterMap.containsKey(DRY_RUN);
            String parameter = request.getParameter(PARAMETER);
            String oldProperty = request.getParameter(OLD_PROPERTY);
            String newProperty = request.getParameter(NEW_PROPERTY);
            String path = request.getParameter(PATH);

            boolean migrate = parameterMap.containsKey(MIGRATE);
            String replaceOld = request.getParameter(REPLACE_OLD);
            String replaceNew = request.getParameter(REPLACE_NEW);

            if (isDryRun) {
                LOGGER.info("----DRY RUN----");
                writer.print(sb);
            }

            MigrationValueMap valueMap = new MigrationValueMap(parameter, path, oldProperty, newProperty, replaceOld, replaceNew, isDryRun, migrate);


            if (!valueMap.isValidForRegularMigration() && !valueMap.isValidForReplaceMigration()) {
                sb.append("Not all required parameters are provided.\n");
                sb.append("For the replace full value script :\n");
                sb.append("Please provide an oldproperty, a newproperty, a parameter and a path\n\n");
                sb.append("For the replace partial value script :\n");
                sb.append("Please provide migrate, replaceOld, replaceNew, a parameter and a path\n\n");
                writer.write(sb.toString());
                writer.close();
                return;
            }

            ResourceResolver resourceResolver = request.getResourceResolver();

            sb.append("The following paths contain a property that has been altered :\n\n");

            propertyMigrationService.migrateProperties(resourceResolver, valueMap, sb);

            sb.append("\n\nFinishing script to remove invalid paths on nodes.");
            writer.write(sb.toString());

        } catch (Exception e) {
            LOGGER.error("Script to remove invalid paths on nodes failed because of {}: ", e.getMessage());
        }
    }

    public void writeInformation(PrintWriter writer, StringBuilder stringBuilder) {
        stringBuilder.append("This script will find nodes based on the path & oldProperty\n");
        stringBuilder.append("Adding isDryRun as a parameter to the script will show what page will be changed without committing.\n\n");
        stringBuilder.append("An example for the path parameter would be : /content/languagemasters/en\n");
        stringBuilder.append("An example for the parameter parameter would be : cq:designPath\n");
        stringBuilder.append("An example for the oldProperty parameter would be : /etc/designs/business\n\n");
        stringBuilder.append("An example for the newProperty parameter would be : /apps/settings/wcm/designs/business\n\n");
        stringBuilder.append("A full example script call would be :\n\n");
        stringBuilder.append("url/services/property/migration?path=/content/languagemasters/en&parameter=cq:designPath&oldProperty=/etc/designs/business&newProperty=/apps/settings/wcm/designs/business&isDryRun=true\n\n");

        stringBuilder.append("ALWAYS RUN DRYRUN FIRST AND CHECK IF PATHS ARE INDEED CORRECT\n\n\n");

        stringBuilder.append("Alternatively - the script can be used to replace values in properties.\n\n");
        stringBuilder.append("An example for the path parameter would be : /content/languagemasters\n");
        stringBuilder.append("An example for the parameter parameter would be : cq:designPath\n");
        stringBuilder.append("An example for the replaceOld parameter would be : /etc/designs\n\n");
        stringBuilder.append("An example for the replaceNew parameter would be : /apps/settings/wcm/designs\n\n");
        stringBuilder.append("-migrate- will need to be added for this to take effect aswell\n\n");
        stringBuilder.append("A full example script call would be :\n\n");
        stringBuilder.append("url/services/property/migration?path=/content/languagemasters&parameter=cq:designPath&replaceOld=/etc/designs&replaceNew=/apps/settings/wcm/designs&migrate=true&isDryRun=true\n\n");
        writer.write(stringBuilder.toString());
    }

}
