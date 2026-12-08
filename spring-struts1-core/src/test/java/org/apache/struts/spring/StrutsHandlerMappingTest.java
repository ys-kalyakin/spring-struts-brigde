package org.apache.struts.spring;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.support.GenericWebApplicationContext;

import org.apache.struts.Globals;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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

    private StrutsHandlerMapping mappingWith(ModuleConfig module,
        String... patterns) throws Exception {
        GenericWebApplicationContext context =
            new GenericWebApplicationContext();
        MockServletContext servletContext = new MockServletContext();
        context.setServletContext(servletContext);
        servletContext.setAttribute(Globals.MODULE_KEY, module);
        servletContext.setAttribute(Globals.MODULE_PREFIXES_KEY,
            new String[0]);
        context.refresh();
        StrutsHandlerMapping mapping =
            new StrutsHandlerMapping(new ActionServlet());
        mapping.setApplicationContext(context);
        mapping.setServletContext(servletContext);
        mapping.setServletMappings(java.util.List.of(patterns));
        mapping.initApplicationContext();
        return mapping;
    }

    @Test
    void unknownMappingHandlesUnmatchedPath() throws Exception {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        ActionMapping fallback = new ActionMapping();
        fallback.setPath("/fallback");
        fallback.setUnknown(true);
        module.addActionConfig(fallback);

        StrutsHandlerMapping mapping = mappingWith(module);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/anything.do");

        assertSame(fallback, mapping.getHandlerInternal(request));
    }

    @Test
    void noUnknownMappingLeavesUnmatchedPathUnhandled() throws Exception {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        StrutsHandlerMapping mapping = mappingWith(module);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/anything.do");

        assertNull(mapping.getHandlerInternal(request));
    }

    @Test
    void allConfiguredPatternsRouteToActions() throws Exception {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        ActionMapping action = new ActionMapping();
        action.setPath("/Welcome");
        module.addActionConfig(action);
        StrutsHandlerMapping mapping = mappingWith(module, "*.do",
            "/action/*");

        MockHttpServletRequest extension = new MockHttpServletRequest();
        extension.setServletPath("/Welcome.do");
        assertSame(action, mapping.getHandlerInternal(extension));

        MockHttpServletRequest pathMapped = new MockHttpServletRequest();
        pathMapped.setServletPath("/action/Welcome");
        assertSame(action, mapping.getHandlerInternal(pathMapped));

        MockHttpServletRequest nonStruts = new MockHttpServletRequest();
        nonStruts.setServletPath("/api/ping");
        assertNull(mapping.getHandlerInternal(nonStruts));
    }

    @Test
    void modulePrefixedPatternRoutesToModuleAction() throws Exception {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("/admin");
        ActionMapping action = new ActionMapping();
        action.setPath("/Welcome");
        module.addActionConfig(action);

        GenericWebApplicationContext context =
            new GenericWebApplicationContext();
        MockServletContext servletContext = new MockServletContext();
        context.setServletContext(servletContext);
        servletContext.setAttribute(Globals.MODULE_KEY + "/admin", module);
        servletContext.setAttribute(Globals.MODULE_PREFIXES_KEY,
            new String[] {"/admin"});
        context.refresh();
        StrutsHandlerMapping mapping =
            new StrutsHandlerMapping(new ActionServlet());
        mapping.setApplicationContext(context);
        mapping.setServletContext(servletContext);
        mapping.setServletMappings(java.util.List.of("*.do"));
        mapping.initApplicationContext();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/admin/Welcome.do");
        assertSame(action, mapping.getHandlerInternal(request));
    }
}
