package org.apache.struts.spring;

import java.util.EventListener;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterRegistration;
import jakarta.servlet.ServletConfig;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockServletConfig;
import org.springframework.mock.web.MockServletContext;

import org.apache.struts.action.ActionServlet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for the engine initializer: Boot's registration beans must win
 * over the initializer's late programmatic registrations.
 */
class StrutsEngineInitializerTest {

    @Test
    void skipsRegistrationsProvidedByTheStarter() throws Exception {
        RecordingServletContext servletContext = new RecordingServletContext();
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean("springRequestContext", Object.class,
            Object::new);
        context.registerBean("strutsFormMutexListener", Object.class,
            Object::new);
        context.refresh();

        ActionServlet servlet = new ActionServlet() {
            @Override
            public void init(ServletConfig config) {
                // The test does not need the full engine configuration.
            }
        };
        StrutsEngineInitializer initializer =
            new StrutsEngineInitializer(servlet);
        initializer.setApplicationContext(context);
        initializer.setServletConfig(
            new MockServletConfig(servletContext, "action"));

        initializer.afterPropertiesSet();

        assertEquals(0, servletContext.listeners,
            "The starter's listener registration must win");
        assertEquals(0, servletContext.filters,
            "The starter's filter registration must win");
        context.close();
    }

    static class RecordingServletContext extends MockServletContext {

        int listeners;

        int filters;

        @Override
        public void addListener(Class<? extends EventListener> listenerClass) {
            listeners++;
        }

        @Override
        public void addListener(String className) {
            listeners++;
        }

        @Override
        public <T extends EventListener> void addListener(T listener) {
            listeners++;
        }

        @Override
        public FilterRegistration.Dynamic addFilter(String filterName,
            Class<? extends Filter> filterClass) {
            filters++;
            return null;
        }

        @Override
        public FilterRegistration.Dynamic addFilter(String filterName,
            Filter filter) {
            filters++;
            return null;
        }

        @Override
        public FilterRegistration.Dynamic addFilter(String filterName,
            String className) {
            filters++;
            return null;
        }
    }
}
