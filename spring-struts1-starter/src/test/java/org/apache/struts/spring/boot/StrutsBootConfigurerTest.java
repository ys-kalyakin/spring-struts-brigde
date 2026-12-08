package org.apache.struts.spring.boot;

import java.util.Locale;

import jakarta.servlet.ServletConfig;

import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.mock.web.MockServletConfig;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.ServletConfigAware;
import org.springframework.web.context.support.GenericWebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for the Boot-mode engine configurer: it must not touch
 * application beans and must keep Struts messages reachable when the
 * application source already has a parent.
 */
class StrutsBootConfigurerTest {

    @Test
    void leavesApplicationServletConfigAwareBeansUntouched() {
        MockServletContext servletContext = new MockServletContext();
        GenericWebApplicationContext context = new GenericWebApplicationContext();
        context.setServletContext(servletContext);
        context.refresh();

        UserConfigAware bean = new UserConfigAware();
        ServletConfig own = new MockServletConfig(servletContext, "user");
        bean.setServletConfig(own);

        StrutsBootConfigurer configurer = new StrutsBootConfigurer();
        configurer.setApplicationContext(context);
        configurer.postProcessBeforeInitialization(bean, "userBean");

        assertSame(own, bean.servletConfig,
            "The engine must not overwrite an application ServletConfigAware");
    }

    @Test
    void appendsStrutsMessagesWhenApplicationSourceHasParent() {
        StaticMessageSource existingParent = new StaticMessageSource();
        StaticMessageSource applicationSource = new StaticMessageSource();
        applicationSource.setParentMessageSource(existingParent);
        StaticMessageSource strutsSource = new StaticMessageSource();
        strutsSource.addMessage("struts.key", Locale.ROOT, "struts-value");

        GenericWebApplicationContext context = new GenericWebApplicationContext();
        context.registerBean("messageSource", MessageSource.class,
            () -> applicationSource);
        context.registerBean("strutsMessageSource", MessageSource.class,
            () -> strutsSource);
        context.refresh();

        StrutsBootConfigurer configurer = new StrutsBootConfigurer();
        configurer.setApplicationContext(context);
        configurer.afterSingletonsInstantiated();

        assertEquals("struts-value", applicationSource.getMessage(
            "struts.key", null, Locale.ROOT),
            "Struts keys must stay reachable through the application source");
    }

    static class UserConfigAware implements ServletConfigAware {

        ServletConfig servletConfig;

        @Override
        public void setServletConfig(ServletConfig servletConfig) {
            this.servletConfig = servletConfig;
        }
    }
}
