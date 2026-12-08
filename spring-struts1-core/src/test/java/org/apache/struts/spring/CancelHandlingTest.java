package org.apache.struts.spring;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.apache.struts.Globals;
import org.apache.struts.action.ActionErrors;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.action.InvalidCancelException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for the opt-in cancel handling.
 */
class CancelHandlingTest {

    private final AtomicInteger validations = new AtomicInteger();

    private RequestProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new RequestProcessor(new ActionServlet(),
            new StrutsInstanceResolver());
    }

    private ActionMapping mapping(boolean cancellable) {
        ActionMapping mapping = new ActionMapping();
        mapping.setPath("/cancel");
        mapping.setCancellable(cancellable);
        return mapping;
    }

    private MockHttpServletRequest request(boolean cancel) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (cancel) {
            request.setAttribute(Globals.CANCEL_KEY, Boolean.TRUE);
        }
        return request;
    }

    @Test
    void cancellableMappingSkipsValidation() throws Exception {
        ActionForm form = new CountingForm(validations);
        boolean handled = processor.processValidate(request(true),
            new MockHttpServletResponse(), mapping(true), form);

        assertFalse(handled);
        assertEquals(0, validations.get());
    }

    @Test
    void nonCancellableMappingRejectsCancel() {
        ActionForm form = new CountingForm(validations);

        assertThrows(InvalidCancelException.class,
            () -> processor.processValidate(request(true),
                new MockHttpServletResponse(), mapping(false), form));
        assertEquals(0, validations.get());
    }

    @Test
    void ordinaryRequestStillValidates() throws Exception {
        ActionForm form = new CountingForm(validations);
        boolean handled = processor.processValidate(request(false),
            new MockHttpServletResponse(), mapping(false), form);

        assertFalse(handled);
        assertEquals(1, validations.get());
    }

    static class CountingForm extends ActionForm {

        private static final long serialVersionUID = 1L;

        private final AtomicInteger validations;

        CountingForm(AtomicInteger validations) {
            this.validations = validations;
        }

        @Override
        public ActionErrors validate(ActionMapping mapping,
            jakarta.servlet.http.HttpServletRequest request) {
            validations.incrementAndGet();
            return new ActionErrors();
        }
    }
}
