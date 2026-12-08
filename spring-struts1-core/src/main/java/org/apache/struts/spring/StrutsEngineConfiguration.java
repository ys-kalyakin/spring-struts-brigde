package org.apache.struts.spring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import org.apache.struts.action.ActionServlet;

/**
 * Convenience Spring configuration declaring the engine beans: the
 * <code>ActionServlet</code> compatibility facade, the initializer that
 * feeds it the front servlet's init-params, the instance resolver and the
 * Spring MVC handler mapping/adapter pair. Applications import this
 * configuration (the Spring Boot starter in phase 4 will do it
 * automatically).
 */
@Configuration
public class StrutsEngineConfiguration {

    @Bean
    public static StrutsEngineRegistrar strutsEngineRegistrar() {
        return new StrutsEngineRegistrar();
    }

    @Bean
    public ActionServlet actionServlet(StrutsInstanceResolver resolver,
        Environment environment) {
        ActionServlet servlet = new ActionServlet();
        servlet.setInstanceResolver(resolver);
        String processor = environment.getProperty(
            "spring.struts1.request-processor");
        if (processor == null) {
            processor = environment.getProperty(
                "spring.struts1.requestProcessor");
        }
        if (processor != null && !processor.isBlank()) {
            servlet.setDefaultProcessorClass(processor.trim());
        }
        return servlet;
    }

    @Bean
    public StrutsEngineInitializer strutsEngineInitializer(
        ActionServlet actionServlet) {
        return new StrutsEngineInitializer(actionServlet);
    }

    @Bean
    public StrutsInstanceResolver strutsInstanceResolver() {
        return new StrutsInstanceResolver();
    }

    @Bean
    public StrutsHandlerMapping strutsHandlerMapping(
        ActionServlet actionServlet, Environment environment) {
        StrutsHandlerMapping mapping = new StrutsHandlerMapping(actionServlet);
        // Manual imports do not necessarily have Boot's Binder; accept the
        // canonical and relaxed spellings and a comma-separated list.
        String patterns = environment.getProperty(
            "spring.struts1.mapping.url-pattern");
        if (patterns == null) {
            patterns = environment.getProperty(
                "spring.struts1.mapping.urlPattern");
        }
        if (patterns != null) {
            java.util.List<String> parsed = java.util.Arrays.stream(
                    patterns.split("\\s*,\\s*"))
                .filter(pattern -> !pattern.isEmpty())
                .toList();
            if (parsed.isEmpty()) {
                throw new IllegalArgumentException(
                    "Unsupported servlet mapping: " + patterns);
            }
            mapping.setServletMappings(parsed);
        }
        return mapping;
    }

    @Bean
    public StrutsHandlerAdapter strutsHandlerAdapter(
        ActionServlet actionServlet, StrutsInstanceResolver resolver) {
        return new StrutsHandlerAdapter(actionServlet, resolver);
    }
}
