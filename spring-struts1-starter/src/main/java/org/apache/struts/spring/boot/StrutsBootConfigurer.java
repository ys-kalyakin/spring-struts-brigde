package org.apache.struts.spring.boot;

import java.util.List;

import jakarta.servlet.ServletContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.HierarchicalMessageSource;
import org.springframework.context.MessageSource;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.web.context.ServletConfigAware;
import org.springframework.web.context.WebApplicationContext;

import org.apache.struts.spring.EnvironmentServletConfig;
import org.apache.struts.spring.StrutsBootMode;
import org.apache.struts.spring.StrutsEngineInitializer;
import org.apache.struts.spring.StrutsEngineRegistrar;
import org.apache.struts.spring.StrutsHandlerMapping;
import org.apache.struts.spring.StrutsMessageSource;

/**
 * Applies the Boot-mode configuration to the engine beans of the root
 * context: injects the {@link EnvironmentServletConfig} adapter into the
 * engine's {@link ServletConfigAware} beans (the registrar builds its own
 * adapter earlier, during the bean-definition phase) and synchronizes the
 * handler mapping with <code>spring.struts1.mapping.url-pattern</code>.
 * Application beans are never touched.
 *
 * <p>The handler mapping is also promoted to the highest precedence: in the
 * Boot root context the MVC resource handler (<code>/**</code>) would
 * otherwise intercept action requests before the Struts mapping is
 * consulted.</p>
 *
 * <p>Registered as a static bean so it exists before regular singletons are
 * created; the servlet context is resolved lazily at injection time, when
 * the Boot web server has already created it.</p>
 */
public class StrutsBootConfigurer implements BeanPostProcessor,
    ApplicationContextAware, SmartInitializingSingleton, StrutsBootMode {

    private static final Logger log =
        LoggerFactory.getLogger(StrutsBootConfigurer.class);

    private ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext)
        throws BeansException {
        this.applicationContext = applicationContext;
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean,
        String beanName) throws BeansException {
        if ((bean instanceof StrutsEngineRegistrar
                || bean instanceof StrutsEngineInitializer)
            && bean instanceof ServletConfigAware aware) {
            EnvironmentServletConfig config = buildServletConfig();
            if (config.getServletContext() != null) {
                aware.setServletConfig(config);
            }
        }
        if (bean instanceof StrutsHandlerMapping mapping) {
            mapping.setOrder(Ordered.HIGHEST_PRECEDENCE);
            mapping.setServletMappings(urlPatterns());
        }
        return bean;
    }

    @Override
    public void afterSingletonsInstantiated() {
        // Boot creates the internal messageSource before regular
        // BeanPostProcessors run, so attach again once all singletons exist.
        if (applicationContext.containsBean("messageSource")) {
            Object source = applicationContext.getBean("messageSource");
            if (source instanceof MessageSource messageSource
                && !(messageSource instanceof StrutsMessageSource)) {
                attachStrutsSource(messageSource);
            }
        }
    }

    private void attachStrutsSource(MessageSource source) {
        MessageSource strutsSource = strutsMessageSource();
        if (strutsSource == null || strutsSource == source) {
            return;
        }
        if (source instanceof HierarchicalMessageSource hierarchical) {
            MessageSource parent = hierarchical.getParentMessageSource();
            if (parent == null) {
                hierarchical.setParentMessageSource(strutsSource);
            } else if (!(parent instanceof StrutsMessageSource)) {
                hierarchical.setParentMessageSource(
                    new StrutsMessageSource(parent, strutsSource));
            }
        } else {
            log.warn("The application MessageSource {} is not hierarchical; "
                + "Struts keys are available only through their named beans",
                source);
        }
    }

    private MessageSource strutsMessageSource() {
        try {
            return applicationContext.getBean("strutsMessageSource",
                MessageSource.class);
        } catch (NoSuchBeanDefinitionException e) {
            return null;
        }
    }

    private Binder binder() {
        return Binder.get(applicationContext.getEnvironment());
    }

    private List<String> urlPatterns() {
        List<String> patterns = binder().bind(
            "spring.struts1.mapping.url-pattern",
            Bindable.listOf(String.class)).orElse(List.of("*.do"));
        if (patterns == null || patterns.isEmpty()) {
            return List.of("*.do");
        }
        return patterns;
    }

    private EnvironmentServletConfig buildServletConfig() {
        ServletContext servletContext = servletContext();
        Environment environment = applicationContext.getEnvironment();
        return new EnvironmentServletConfig(servletContext, environment);
    }

    private ServletContext servletContext() {
        return (applicationContext instanceof WebApplicationContext webContext)
            ? webContext.getServletContext()
            : null;
    }

}
