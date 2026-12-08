package org.apache.struts.spring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the action-level populate/reset selectors.
 */
class PopulateSelectorTest {

    private RequestProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new RequestProcessor(new ActionServlet(),
            new StrutsInstanceResolver());
    }

    private ActionMapping mapping(String populate, String reset) {
        ActionMapping mapping = new ActionMapping();
        mapping.setPath("/selectors");
        mapping.setScope("request");
        mapping.setPopulate(populate);
        mapping.setReset(reset);
        return mapping;
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("name", "Ivan");
        return request;
    }

    @Test
    void allSelectorsResetAndPopulate() throws Exception {
        CountingForm form = new CountingForm();
        processor.processPopulate(request(), mapping("all", "all"), form);

        assertEquals(1, form.resets);
        assertEquals("Ivan", form.name);
    }

    @Test
    void noneSelectorsSkipBothStages() throws Exception {
        CountingForm form = new CountingForm();
        processor.processPopulate(request(), mapping("none", "none"), form);

        assertEquals(0, form.resets);
        assertEquals(null, form.name);
    }

    @Test
    void requestSelectorMatchesAnOrdinaryRequest() {
        ActionMapping mapping = mapping("request", "request");
        MockHttpServletRequest request = request();

        assertTrue(processor.shouldPopulate(request, mapping));
        assertTrue(processor.shouldReset(request, mapping));
    }

    @Test
    void requestSelectorDoesNotMatchForwardedRequest() {
        ActionMapping mapping = mapping("request", "request");
        MockHttpServletRequest request = request();
        request.setAttribute("jakarta.servlet.forward.request_uri",
            "/Original.do");

        assertFalse(processor.shouldPopulate(request, mapping));
        assertFalse(processor.shouldReset(request, mapping));
    }

    @Test
    void forwardSelectorMatchesForwardedRequest() {
        ActionMapping mapping = mapping("forward", "forward");
        MockHttpServletRequest request = request();
        request.setAttribute("jakarta.servlet.forward.request_uri",
            "/Original.do");

        assertTrue(processor.shouldPopulate(request, mapping));
        assertTrue(processor.shouldReset(request, mapping));
    }

    @Test
    void includeSelectorMatchesIncludedRequest() {
        ActionMapping mapping = mapping("include", "include");
        MockHttpServletRequest request = request();
        request.setAttribute("jakarta.servlet.include.request_uri",
            "/Included.do");

        assertTrue(processor.shouldPopulate(request, mapping));
        assertTrue(processor.shouldReset(request, mapping));
    }

    static class CountingForm extends ActionForm {

        private static final long serialVersionUID = 1L;

        int resets;

        String name;

        @Override
        public void reset(ActionMapping mapping,
            jakarta.servlet.http.HttpServletRequest request) {
            resets++;
            name = null;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
