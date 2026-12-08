package org.apache.struts.spring;

import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mock.web.MockHttpServletRequest;

import org.apache.struts.Globals;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for the Struts session locale → Spring LocaleContext bridge.
 */
class LocaleBridgeTest {

    private RequestProcessor processor;

    private ModuleConfig module;

    @BeforeEach
    void setUp() {
        processor = new RequestProcessor(new ActionServlet(),
            new StrutsInstanceResolver());
        module = ModuleConfigFactory.createFactory().createModuleConfig("");
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void requestLocaleBecomesTheSpringLocale() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addPreferredLocale(Locale.GERMANY);

        processor.processLocale(request, module);

        assertEquals(Locale.GERMANY, LocaleContextHolder.getLocale());
        assertEquals(Locale.GERMANY,
            request.getSession().getAttribute(Globals.LOCALE_KEY));
    }

    @Test
    void sessionLocaleWinsOverRequestLocale() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addPreferredLocale(Locale.GERMANY);
        request.getSession().setAttribute(Globals.LOCALE_KEY, Locale.FRENCH);

        processor.processLocale(request, module);

        assertEquals(Locale.FRENCH, LocaleContextHolder.getLocale());
    }
}
