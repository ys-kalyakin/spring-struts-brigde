package org.apache.struts.spring.boot;

import jakarta.servlet.Filter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.context.support.StandardServletEnvironment;
import org.springframework.web.servlet.DispatcherServlet;

import org.apache.struts.action.ActionServlet;
import org.apache.struts.spring.StrutsHandlerMapping;
import org.apache.struts.taglib.spring.TagFormLocator;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auto-configuration of the starter: engine beans without manual import,
 * front servlet registration, conditional tag services, disable switch.
 *
 * <p>The runner uses a {@link GenericWebApplicationContext} (eager bean
 * factory), a servlet environment and a mock servlet context; the engine
 * parses the classpath fixture configuration through the
 * <code>spring.struts1.config</code> property.</p>
 */
@ExtendWith(OutputCaptureExtension.class)
class Struts1AutoConfigurationTest {

    private final WebApplicationContextRunner runner =
        new WebApplicationContextRunner(() -> {
            GenericWebApplicationContext context =
                new GenericWebApplicationContext();
            context.setEnvironment(new StandardServletEnvironment());
            return context;
        })
            .withInitializer(context ->
                context.setServletContext(new MockServletContext()))
            .withPropertyValues(
                "spring.struts1.config=classpath:struts-config.xml")
            .withUserConfiguration(ApplicationFilterConfiguration.class)
            .withConfiguration(AutoConfigurations.of(
                Struts1AutoConfiguration.class));

    @Configuration(proxyBeanMethods = false)
    static class ApplicationFilterConfiguration {

        @Bean
        FilterRegistrationBean<Filter> applicationFilter() {
            FilterRegistrationBean<Filter> registration =
                new FilterRegistrationBean<>(
                    (request, response, chain) ->
                        chain.doFilter(request, response));
            registration.setName("applicationFilter");
            registration.addUrlPatterns("/*");
            return registration;
        }
    }

    @Test
    void registersEngineBeansAndFrontServlet() {
        runner.run(context -> {
            assertThat(context).hasBean("actionServlet");
            assertThat(context).hasBean("strutsEngineRegistrar");
            assertThat(context).hasBean("strutsEngineInitializer");
            assertThat(context).hasBean("strutsInstanceResolver");
            assertThat(context).hasSingleBean(StrutsHandlerMapping.class);
            assertThat(context).hasBean("strutsHandlerAdapter");
            assertThat(context).hasBean("dispatcherServlet");
            assertThat(context).hasBean("multipartResolver");
            assertThat(context).hasBean("springRequestContext");
            assertThat(context).hasBean("applicationFilter");

            FilterRegistrationBean<?> filter = context.getBean(
                "springRequestContext", FilterRegistrationBean.class);
            assertThat(filter.getFilter())
                .isInstanceOf(org.springframework.web.filter
                    .RequestContextFilter.class);
            assertThat(filter.getUrlPatterns()).containsExactly("/*");

            FilterRegistrationBean<?> applicationFilter = context.getBean(
                "applicationFilter", FilterRegistrationBean.class);
            assertThat(applicationFilter.getUrlPatterns())
                .containsExactly("/*");

            ServletRegistrationBean<?> facade = context.getBean(
                "actionServletFacade", ServletRegistrationBean.class);
            assertThat(facade.isEnabled()).isFalse();
            assertThat(context.getBean(ActionServlet.class).getServletConfig())
                .isNotNull();

            ServletRegistrationBean<?> registration = context.getBean(
                "dispatcherServletRegistration",
                ServletRegistrationBean.class);
            assertThat(registration.getServletName()).isEqualTo("action");
            assertThat(registration.getUrlMappings()).containsExactly("*.do", "/");
            assertThat(context.getBeansOfType(ServletRegistrationBean.class)
                .values().stream()
                .filter(servlet -> servlet.getUrlMappings().contains("*.do"))
                .count()).isEqualTo(1);

            assertThat(context.getBean(StrutsHandlerMapping.class)
                .getServletMapping()).isEqualTo("*.do");

            // Tag services: the taglib module is on the test classpath
            assertThat(context).hasSingleBean(TagFormLocator.class);
        });
    }

    @Test
    void logsEffectiveMapping(CapturedOutput output) {
        runner.run(context -> assertThat(
            context.getBean(StrutsHandlerMapping.class)
                .getServletMapping()).isEqualTo("*.do"));

        assertThat(output)
            .contains("Struts handler mapping")
            .contains("*.do")
            .contains("Struts front servlet 'action'");
    }

    @Test
    void mappingPropertySynchronizesServletAndHandler() {
        runner.withPropertyValues(
                "spring.struts1.mapping.url-pattern=/action/*")
            .run(context -> {
                ServletRegistrationBean<?> registration = context.getBean(
                    "dispatcherServletRegistration",
                    ServletRegistrationBean.class);
                assertThat(registration.getUrlMappings())
                    .containsExactly("/action/*", "/");
                assertThat(context.getBean(StrutsHandlerMapping.class)
                    .getServletMapping()).isEqualTo("/action/*");
            });
    }

    @Test
    void relaxedListSynchronizesRegistrationAndHandlerMapping() {
        runner.withPropertyValues(
                "spring.struts1.mapping.urlPattern=*.act,/action/*")
            .run(context -> {
                ServletRegistrationBean<?> registration = context.getBean(
                    "dispatcherServletRegistration",
                    ServletRegistrationBean.class);
                assertThat(registration.getUrlMappings())
                    .containsExactly("*.act", "/action/*", "/");
                assertThat(context.getBean(StrutsHandlerMapping.class)
                    .getServletMappings())
                    .containsExactly("*.act", "/action/*");
                assertThat(context.getBean(StrutsHandlerMapping.class)
                    .getServletMapping()).isEqualTo("*.act");
            });
    }

    @Test
    void appliesBootMvcPropertiesToDispatcherServlet() {
        runner.withPropertyValues(
                "spring.mvc.dispatch-options-request=true",
                "spring.mvc.dispatch-trace-request=true",
                "spring.mvc.log-request-details=true",
                "spring.mvc.publish-request-handled-events=false")
            .run(context -> {
                DispatcherServlet servlet =
                    context.getBean(DispatcherServlet.class);
                assertThat(ReflectionTestUtils.getField(servlet,
                    "dispatchOptionsRequest")).isEqualTo(true);
                assertThat(ReflectionTestUtils.getField(servlet,
                    "dispatchTraceRequest")).isEqualTo(true);
                assertThat(ReflectionTestUtils.getField(servlet,
                    "enableLoggingRequestDetails")).isEqualTo(true);
                assertThat(ReflectionTestUtils.getField(servlet,
                    "publishEvents")).isEqualTo(false);
            });
    }

    @Test
    void classicMultipartModeKeepsTheGuard() {
        runner.run(context -> {
            assertThat(context).hasBean("multipartResolver");
            assertThat(context.getBean("multipartResolver"))
                .isInstanceOf(Struts1AutoConfiguration.StrutsMultipartGuard.class);
        });
    }

    @Test
    void springMultipartModeDisablesTheClassicGuard() {
        runner.withPropertyValues("spring.struts1.multipart.mode=spring")
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).doesNotHaveBean("multipartResolver");
            });
    }

    @Test
    void requestProcessorPropertyAppliesAsDefault() {
        runner.withPropertyValues(
                "spring.struts1.request-processor="
                    + TestRequestProcessor.class.getName())
            .run(context -> assertThat(
                context.getBean(ActionServlet.class).getModuleConfig()
                    .getControllerConfig().getProcessorClass())
                .isEqualTo(TestRequestProcessor.class.getName()));
    }

    @Test
    void explicitProcessorClassWinsOverProperty() {
        runner.withPropertyValues(
                "spring.struts1.request-processor="
                    + OverrideRequestProcessor.class.getName(),
                "spring.struts1.config"
                    + "=classpath:struts-config-custom-processor.xml")
            .run(context -> assertThat(
                context.getBean(ActionServlet.class).getModuleConfig()
                    .getControllerConfig().getProcessorClass())
                .isEqualTo(TestRequestProcessor.class.getName()));
    }

    @Test
    void startsWithoutTagServicesWhenTaglibAbsent() {
        runner.withClassLoader(new FilteredClassLoader(
                org.apache.struts.taglib.spring.StrutsTagServicesConfiguration.class))
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).hasBean("actionServlet");
                assertThat(context).doesNotHaveBean(TagFormLocator.class);
            });
    }

    @Test
    void registersNothingWhenDisabled() {
        runner.withPropertyValues("spring.struts1.enabled=false")
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).doesNotHaveBean("actionServlet");
                assertThat(context).doesNotHaveBean(DispatcherServlet.class);
                assertThat(context).doesNotHaveBean("multipartResolver");
            });
    }

    @Test
    void staysInactiveOutsideServletWebApplications() {
        new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                Struts1AutoConfiguration.class))
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).doesNotHaveBean("actionServlet");
            });
    }
}
