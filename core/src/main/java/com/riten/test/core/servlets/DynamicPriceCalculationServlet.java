package com.riten.test.core.servlets;

import amplexor.belins.exceptions.DynamicPriceCalculationException;
import amplexor.belins.model.calculation.BikeCalculationModel;
import amplexor.belins.model.calculation.CocoonCalculationModel;
import amplexor.belins.model.calculation.MotoCalculationModel;
import amplexor.belins.services.calculator.DynamicBikePriceCalculator;
import amplexor.belins.services.calculator.DynamicCocoonPriceCalculator;
import amplexor.belins.services.calculator.DynamicMotoPriceCalculator;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.ServletResolverConstants;
import org.apache.sling.api.servlets.SlingSafeMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;

import static org.osgi.framework.Constants.SERVICE_DESCRIPTION;
import static org.osgi.framework.Constants.SERVICE_VENDOR;

@Component(
  service = Servlet.class,
  property = {
    ServletResolverConstants.SLING_SERVLET_METHODS + "=GET",
    ServletResolverConstants.SLING_SERVLET_PATHS + "=/bin/forms/dynamicPriceCalculation",
    SERVICE_DESCRIPTION + "=Dynamic Price Calculator - Calculator integration servlet",
    SERVICE_VENDOR + "=Belins",
    "service.ranking:Integer=100",
  }
)
@Designate(ocd = DynamicPriceCalculationServlet.Config.class)
public class DynamicPriceCalculationServlet extends SlingSafeMethodsServlet {

    @ObjectClassDefinition(
      name = "Dynamic Price Calculator servlet",
      description = "Dynamic Price Calculator - This servlet will calculate a dynamic price"
    )

    public @interface Config {
      @AttributeDefinition(
        name = "Dynamic Price Calculator servlet",
        description = "Dynamic Price Calculator - This servlet will calculate a dynamic price"
      )
      boolean enable() default true;;
    }
    public static final String PRODUCT_BIKE = "bike";
    public static final String PRODUCT_MOTO = "moto";
    public static final String PRODUCT_COCOON = "cocoon";
    private static final Gson GSON = new GsonBuilder().create();
    private static final Logger LOGGER = LoggerFactory.getLogger(DynamicPriceCalculationServlet.class);
    private static final String DISCOUNT_PERCENTAGE = "discountPercentage";
    private static  final String PRODUCT = "product";
    private static final String UTF8 = "UTF-8";
    private static final String ERROR_MESSAGE = "Unknown or missing queryParameter 'product'";
    private static final String QUERYPARAM_NOT_FORMATTED = "queryParameter 'product' is not formatted correctly";
    private static final String PRICE = "price";
    private static final String AGE = "age";
    private static final String DISCOUNT_AGE = "discountAge";
    private static final String AMOUNT_OF_CC = "amountOfCc";

    @Reference
    private DynamicBikePriceCalculator calculator;
    @Reference
    private DynamicMotoPriceCalculator calculatorMoto;
    @Reference
    private DynamicCocoonPriceCalculator calculatorCocoon;

    @Override
    protected void doGet(final SlingHttpServletRequest request, final SlingHttpServletResponse response) throws ServletException, IOException {

        String product = request.getParameter(PRODUCT);


        if (StringUtils.isNotBlank(product) && product.startsWith(PRODUCT_BIKE)) {
            handleBikeCalculation(product, request, response);
            return;
        } else if (StringUtils.isNotBlank(product) && product.startsWith(PRODUCT_MOTO)) {
            handleMotoCalculation(product, request, response);
            return;
        }
        else if (StringUtils.isNotBlank(product) && product.startsWith(PRODUCT_COCOON)) {
            handleCocoonCalculation(product, request, response);
            return;
        }

        //no match was found
        response.setCharacterEncoding(UTF8);
        response.getWriter().print(ERROR_MESSAGE);
        response.sendError(HttpServletResponse.SC_BAD_REQUEST);
    }
    private void handleCocoonCalculation(String product, final SlingHttpServletRequest request, final SlingHttpServletResponse response) throws IOException {
        response.setCharacterEncoding(UTF8);
        String productType = getProductType(product);
        if (StringUtils.isBlank(productType)) {
            response.getWriter().print(QUERYPARAM_NOT_FORMATTED);
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        String discountPercentage = request.getParameter(DISCOUNT_PERCENTAGE);

        String priceForm=request.getParameter(PRICE);
        BigDecimal price = new BigDecimal(priceForm);
        String age = request.getParameter(AGE);
        String ageDiscount = request.getParameter(DISCOUNT_AGE);
        int ageInt = 0;
        int discountAge=0;
        BigDecimal discount = getBigDecimalDiscount(discountPercentage);
        ageInt = getIntFromString(age, ageInt);
        discountAge=getIntFromString(ageDiscount, discountAge);
        try {
            CocoonCalculationModel model = calculatorCocoon.calculateCocoonPrice(discount,price,discountAge,ageInt);
            response.getWriter().print(GSON.toJson(model));
        } catch (DynamicPriceCalculationException e) {
            response.getWriter().print(e.getMessage());
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private int getIntFromString(String age, int ageInt) {
        if (StringUtils.isNotBlank(age)) {
            ageInt = Integer.parseInt(age);
        }
        return ageInt;
    }

    private void handleMotoCalculation(String product, final SlingHttpServletRequest request, final SlingHttpServletResponse response) throws IOException {
        response.setCharacterEncoding(UTF8);
        String productType = getProductType(product);
        if (StringUtils.isBlank(productType)) {
            response.getWriter().print(QUERYPARAM_NOT_FORMATTED);
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String discountPercentage = request.getParameter(DISCOUNT_PERCENTAGE);
        String age = request.getParameter(AGE);
        String amountOfCc = request.getParameter(AMOUNT_OF_CC);

        int ageInt = 0;
        int amountOfCcInt = 0;
        BigDecimal discount = getBigDecimalDiscount(discountPercentage);
        amountOfCcInt = getIntFromString(amountOfCc, amountOfCcInt);
        try {
            MotoCalculationModel model = calculatorMoto.calculateMotoPrice(product,discount,amountOfCcInt);

            response.getWriter().print(GSON.toJson(model));
        } catch (DynamicPriceCalculationException e) {
            response.getWriter().print(e.getMessage());
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private BigDecimal getBigDecimalDiscount(String discountPercentage) {
        BigDecimal discount = new BigDecimal("0.0");
        if (StringUtils.isNotBlank(discountPercentage)) {
            double percentage = Double.valueOf(discountPercentage);
            if (StringUtils.isNotEmpty(discountPercentage) && percentage > 0) {
                percentage = 1 - percentage / 100;
                discount = BigDecimal.valueOf(percentage);
            }
        }
        return discount;
    }

    private void handleBikeCalculation(String product, final SlingHttpServletRequest request, final SlingHttpServletResponse response) throws IOException {
        response.setCharacterEncoding(UTF8);

        String productType = getProductType(product);

        if (StringUtils.isBlank(productType)) {
            response.getWriter().print(QUERYPARAM_NOT_FORMATTED);
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String bikePrice = request.getParameter("bikePrice");
        String bikeType = request.getParameter("bikeType");
        String postalCode = StringUtils.defaultIfBlank(request.getParameter("postalCode"), request.getParameter("zipCode"));
        String discountPercentage = request.getParameter(DISCOUNT_PERCENTAGE);
        BigDecimal discount = getBigDecimalDiscount(discountPercentage);
        try {
            BikeCalculationModel model = calculator.calculateBikePrice(productType, discount, bikePrice, bikeType, postalCode);

            response.getWriter().print(GSON.toJson(model));
        } catch (DynamicPriceCalculationException e) {
            response.getWriter().print(e.getMessage());
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }


    /*
     * Retrieve the product type from the product string
     * Formatting of the product string should be:
     *          productName-productType
     */
    private String getProductType(String product) {
        if (StringUtils.isEmpty(product)) {
            return "";
        }

        String[] splits = product.split("-");

        if (ArrayUtils.getLength(splits) < 2) {
            return null;
        }
        return splits[1];
    }

}
