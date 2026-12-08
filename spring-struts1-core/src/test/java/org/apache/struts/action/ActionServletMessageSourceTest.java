package org.apache.struts.action;

import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.context.support.StaticMessageSource;

import org.apache.struts.spring.StrutsMessageSource;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for the application MessageSource injection guard.
 */
class ActionServletMessageSourceTest {

    @Test
    void customApplicationSourceIsUsed() {
        GenericApplicationContext context = new GenericApplicationContext();
        MessageSource source = new StaticMessageSource();
        context.registerBean("messageSource", MessageSource.class,
            () -> source);
        context.refresh();
        try {
            ActionServlet servlet = new ActionServlet();
            servlet.setApplicationContext(context);

            assertSame(source, servlet.applicationMessageSource());
        } finally {
            context.close();
        }
    }

    @Test
    void strutsBridgeIsNeverInjectedBack() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean("messageSource", MessageSource.class,
            () -> new StrutsMessageSource(null, new StaticMessageSource()));
        context.refresh();
        try {
            ActionServlet servlet = new ActionServlet();
            servlet.setApplicationContext(context);

            assertNull(servlet.applicationMessageSource());
        } finally {
            context.close();
        }
    }

    @Test
    void bootCoexistenceKeepsTheBundleSource() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean("messageSource", MessageSource.class,
            StaticMessageSource::new);
        context.registerBean("strutsMessageSource", MessageSource.class,
            StaticMessageSource::new);
        context.refresh();
        try {
            ActionServlet servlet = new ActionServlet();
            servlet.setApplicationContext(context);

            assertNull(servlet.applicationMessageSource());
        } finally {
            context.close();
        }
    }
}
