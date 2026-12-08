package org.apache.struts.spring;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.support.GenericWebApplicationContext;

import org.apache.struts.action.ActionServlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Default precedence of the engine's handler mapping: it must run before
 * catch-all resource and default-servlet mappings of a shared
 * <code>DispatcherServlet</code>.
 */
class StrutsHandlerMappingTest {

    @Test
    void warnsWhenMappingIsDisabled() throws Exception {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream original = System.err;
        System.setErr(new PrintStream(captured, true,
            StandardCharsets.UTF_8));
        try {
            GenericWebApplicationContext context =
                new GenericWebApplicationContext();
            context.setServletContext(new MockServletContext());
            context.refresh();
            try {
                StrutsHandlerMapping mapping =
                    new StrutsHandlerMapping(new ActionServlet());
                mapping.setApplicationContext(context);
                mapping.setServletContext(context.getServletContext());
                mapping.setServletMapping(null);
                mapping.initApplicationContext();
            } finally {
                context.close();
            }
        } finally {
            System.setErr(original);
        }

        assertTrue(captured.toString(StandardCharsets.UTF_8)
            .contains("action requests will not be routed"));
    }

    @Test
    void defaultsToDoMapping() {
        StrutsHandlerMapping mapping =
            new StrutsHandlerMapping(new ActionServlet());

        assertEquals("*.do", mapping.getServletMapping());
    }

    @Test
    void defaultsToHighestPrecedence() {
        StrutsHandlerMapping mapping =
            new StrutsHandlerMapping(new ActionServlet());

        assertEquals(Ordered.HIGHEST_PRECEDENCE, mapping.getOrder());
    }

    @Test
    void orderCanBeOverridden() {
        StrutsHandlerMapping mapping =
            new StrutsHandlerMapping(new ActionServlet());

        mapping.setOrder(Ordered.LOWEST_PRECEDENCE);

        assertEquals(Ordered.LOWEST_PRECEDENCE, mapping.getOrder());
    }
}
