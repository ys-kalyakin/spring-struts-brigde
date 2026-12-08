package org.apache.struts.extras.actions;

import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.apache.struts.Globals;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reference behavior of {@link LocaleAction}.
 */
class LocaleActionTest {

    @Test
    void languageAndCountrySetTheSessionLocale() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        LocaleForm form = new LocaleForm();
        form.setLanguage("fr");
        form.setCountry("FR");
        ActionMapping mapping = mappingWithSuccess();

        new LocaleAction().execute(mapping, form, request,
            new MockHttpServletResponse());

        assertEquals(Locale.FRANCE,
            request.getSession().getAttribute(Globals.LOCALE_KEY));
    }

    @Test
    void pagePropertyControlsTheForward() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        LocaleForm form = new LocaleForm();
        form.setLanguage("de");
        form.setPage("/next.jsp");

        ActionForward forward = new LocaleAction().execute(mappingWithSuccess(),
            form, request, new MockHttpServletResponse());

        assertEquals("/next.jsp", forward.getPath());
    }

    @Test
    void missingPageUsesTheSuccessForward() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        LocaleForm form = new LocaleForm();
        form.setLanguage("de");

        ActionForward forward = new LocaleAction().execute(mappingWithSuccess(),
            form, request, new MockHttpServletResponse());

        assertEquals("/success.jsp", forward.getPath());
    }

    private ActionMapping mappingWithSuccess() {
        ActionMapping mapping = new ActionMapping();
        mapping.addForwardConfig(
            new ActionForward("success", "/success.jsp", false));
        return mapping;
    }

    /** Form bean with the reference LocaleAction properties. */
    public static class LocaleForm extends ActionForm {

        private static final long serialVersionUID = 1L;

        private String language;
        private String country;
        private String page;

        public String getLanguage() {
            return language;
        }

        public void setLanguage(String language) {
            this.language = language;
        }

        public String getCountry() {
            return country;
        }

        public void setCountry(String country) {
            this.country = country;
        }

        public String getPage() {
            return page;
        }

        public void setPage(String page) {
            this.page = page;
        }
    }
}
