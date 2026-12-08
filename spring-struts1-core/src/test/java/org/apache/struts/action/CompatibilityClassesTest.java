package org.apache.struts.action;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

import org.apache.struts.config.ConfigHelper;
import org.apache.struts.util.ServletContextWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Compile and behavior coverage for the ported public compatibility classes.
 */
class CompatibilityClassesTest {

    @Test
    void mappingSubclassesDefaultTheirScope() {
        assertEquals("request", new RequestActionMapping().getScope());
        assertEquals("session", new SessionActionMapping().getScope());
    }

    @Test
    void forwardingAndRedirectingForwardsSetTheFlag() {
        ForwardingActionForward forward =
            new ForwardingActionForward("/next.jsp");
        RedirectingActionForward redirect =
            new RedirectingActionForward("/next.jsp");

        assertFalse(forward.getRedirect());
        assertTrue(redirect.getRedirect());
        assertEquals("/next.jsp", forward.getPath());
        assertEquals("/next.jsp", redirect.getPath());
    }

    @Test
    void configHelperReadsRequestAndApplicationAttributes() {
        MockServletContext context = new MockServletContext();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        ConfigHelper helper = new ConfigHelper(context, request, response);

        assertNull(helper.getMessageResources());
        assertNull(helper.getMapping());
        assertNull(helper.getActionForm());
    }

    @Test
    void servletContextWriterLogsCompleteLines() {
        MockServletContext context = new MockServletContext();
        ServletContextWriter writer = new ServletContextWriter(context);

        writer.print("hello");
        writer.println();
        writer.flush();

        assertFalse(writer.checkError());
    }
}
