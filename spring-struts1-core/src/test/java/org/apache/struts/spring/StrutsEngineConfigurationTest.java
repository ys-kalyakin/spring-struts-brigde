package org.apache.struts.spring;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import org.apache.struts.action.ActionServlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Manual engine configuration resolves the shared servlet-mapping property,
 * so a non-starter import behaves like the starter.
 */
class StrutsEngineConfigurationTest {

    private final StrutsEngineConfiguration configuration =
        new StrutsEngineConfiguration();

    @Test
    void appliesFirstConfiguredPattern() {
        MockEnvironment environment = new MockEnvironment()
            .withProperty("spring.struts1.mapping.url-pattern",
                "/action/*,*.do");

        StrutsHandlerMapping mapping = configuration.strutsHandlerMapping(
            new ActionServlet(), environment);

        assertEquals("/action/*", mapping.getServletMapping());
    }

    @Test
    void acceptsRelaxedNameAndAllPatterns() {
        MockEnvironment environment = new MockEnvironment()
            .withProperty("spring.struts1.mapping.urlPattern",
                "*.do,/action/*");

        StrutsHandlerMapping mapping = configuration.strutsHandlerMapping(
            new ActionServlet(), environment);

        assertEquals("*.do", mapping.getServletMapping());
        assertEquals(java.util.List.of("*.do", "/action/*"),
            mapping.getServletMappings());
    }

    @Test
    void defaultsToDoWithoutProperty() {
        StrutsHandlerMapping mapping = configuration.strutsHandlerMapping(
            new ActionServlet(), new MockEnvironment());

        assertEquals("*.do", mapping.getServletMapping());
    }

    @Test
    void wiresResolverAndDefaultRequestProcessor() {
        StrutsInstanceResolver resolver = new StrutsInstanceResolver();
        MockEnvironment environment = new MockEnvironment()
            .withProperty("spring.struts1.request-processor",
                "com.example.Processor");

        ActionServlet servlet =
            configuration.actionServlet(resolver, environment);

        assertSame(resolver, servlet.getInstanceResolver());
        assertEquals("com.example.Processor",
            servlet.getDefaultProcessorClass());
    }

    @Test
    void rejectsBlankConfiguredPattern() {
        MockEnvironment environment = new MockEnvironment()
            .withProperty("spring.struts1.mapping.url-pattern", " ");

        assertThrows(IllegalArgumentException.class,
            () -> configuration.strutsHandlerMapping(
                new ActionServlet(), environment));
    }
}
