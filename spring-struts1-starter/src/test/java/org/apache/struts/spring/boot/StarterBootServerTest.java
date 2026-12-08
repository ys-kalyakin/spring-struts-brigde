package org.apache.struts.spring.boot;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.boot.web.server.servlet.ConfigurableServletWebServerFactory;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.handler.MappedInterceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests of the starter on a real server: a Boot application
 * with the starter runs on embedded Tomcat, and requests pass the full
 * engine lifecycle (config parsing, populate, execute, JSP forward through
 * the tag libraries). Always a real container, never a mock stack.
 */
@ExtendWith(OutputCaptureExtension.class)
class StarterBootServerTest {

    private static final CountingInterceptor GLOBAL =
        new CountingInterceptor();

    private static final CountingInterceptor API =
        new CountingInterceptor();

    private static final CountingInterceptor DUPLICATE =
        new CountingInterceptor();

    private static final AtomicReference<CountDownLatch> COMPLETIONS =
        new AtomicReference<>(new CountDownLatch(2));

    private final HttpClient client = HttpClient.newHttpClient();

    @SpringBootApplication
    static class App {

        @Bean
        WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> docRoot() {
            return factory -> factory.setDocumentRoot(
                Path.of("src/test/resources/webapp").toFile());
        }

        @Bean
        MappedInterceptor duplicateInterceptor() {
            return new MappedInterceptor(new String[]{"/**"}, DUPLICATE);
        }

        @Bean
        WebMvcConfigurer mvcInterceptors(
            MappedInterceptor duplicateInterceptor) {
            return new WebMvcConfigurer() {
                @Override
                public void addInterceptors(InterceptorRegistry registry) {
                    registry.addInterceptor(GLOBAL);
                    registry.addInterceptor(API)
                        .addPathPatterns("/api/**");
                    registry.addInterceptor(duplicateInterceptor);
                }
            };
        }
    }

    @Test
    void mvcInterceptorsWrapActionRequests() throws Exception {
        resetInterceptors();
        try (ConfigurableApplicationContext context = new SpringApplication(
                App.class).run("--server.port=0",
                "--spring.struts1.config=classpath:struts-config.xml")) {
            String base = baseUrl(context);

            HttpResponse<String> response =
                get(base + "/welcome.do?name=Intercepted");
            assertEquals(200, response.statusCode(), response.body());
            assertTrue(COMPLETIONS.get().await(2, TimeUnit.SECONDS),
                "afterCompletion must run for the action request");

            assertEquals(1, GLOBAL.pre.get(),
                "a WebMvcConfigurer interceptor must run preHandle");
            assertEquals(1, GLOBAL.post.get(),
                "the null ModelAndView must not skip postHandle");
            assertEquals(1, GLOBAL.after.get(),
                "the null ModelAndView must not skip afterCompletion");
            assertEquals(0, API.pre.get(),
                "a path-mapped interceptor must not run for .do");
            assertEquals(1, DUPLICATE.pre.get(),
                "a MappedInterceptor bean must run once");
        }
    }

    @Test
    void warnsOnceForMissingAction(CapturedOutput output) throws Exception {
        try (ConfigurableApplicationContext context = new SpringApplication(
                App.class).run("--server.port=0",
                "--spring.struts1.config=classpath:struts-config.xml")) {
            String base = baseUrl(context);

            assertEquals(404, get(base + "/missing.do").statusCode());
            assertEquals(404, get(base + "/other-missing.do").statusCode());
        }

        String log = output.toString();
        int first = log.indexOf("no action mapping exists");
        assertTrue(first >= 0, "the first miss must warn: " + log);
        assertTrue(log.indexOf("no action mapping exists", first + 1) < 0,
            "later misses must stay at DEBUG: " + log);
        assertTrue(log.contains("/missing.do"),
            "the warning must name the request path");
    }

    @Test
    void extensionMappingLifecycle() throws Exception {
        try (ConfigurableApplicationContext context = new SpringApplication(
                App.class).run("--server.port=0",
                "--spring.struts1.config=classpath:struts-config.xml")) {
            String base = baseUrl(context);

            HttpResponse<String> response =
                get(base + "/welcome.do?name=SpringBoot");
            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains(
                    "Welcome from the starter test bundle"),
                "The message bundle must be reachable from the JSP");
            assertTrue(response.body().contains("form-name=SpringBoot"),
                "The request parameter must be populated into the form");

            HttpResponse<String> unknown = get(base + "/unknown.do");
            assertEquals(404, unknown.statusCode(),
                "Unregistered action paths yield 404");

            assertFalse(get(base + "/").statusCode() == 500,
                "Non-action paths are outside the engine");
        }
    }

    @Test
    void pathMappedMappingProperty() throws Exception {
        try (ConfigurableApplicationContext context = new SpringApplication(
                App.class)
                .run("--server.port=0",
                    "--spring.struts1.config=classpath:struts-config.xml",
                    "--spring.struts1.mapping.url-pattern=/action/*")) {
            String base = baseUrl(context);
            HttpResponse<String> response =
                get(base + "/action/welcome?name=PathMapped");
            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("form-name=PathMapped"),
                "Path-mapped requests route with the same lifecycle");
        }
    }

    @Test
    void unsupportedProcessorClassFailsApplicationStartup() {
        Exception failure = assertThrows(Exception.class,
            () -> new SpringApplication(App.class).run("--server.port=0",
                "--spring.struts1.config"
                    + "=classpath:struts-config-unsupported-processor.xml"));

        StringBuilder messages = new StringBuilder();
        Throwable cause = failure;
        while (cause != null) {
            messages.append(cause.getMessage()).append(' ');
            cause = cause.getCause();
        }
        assertTrue(messages.toString().contains("processorClass"),
            "Startup failure must name the property: " + messages);
        assertTrue(
            messages.toString().contains("com.example.SecureRequestProcessor"),
            "Startup failure must name the offending value: " + messages);
        assertTrue(messages.toString().contains("cannot be loaded"),
            "Startup failure must explain the class problem: " + messages);
        assertTrue(messages.toString()
                .contains("org.apache.struts.spring.RequestProcessor"),
            "Startup failure must name the required base type: " + messages);
    }

    @Test
    void customProcessorClassStartsAndHandlesRequests() throws Exception {
        try (ConfigurableApplicationContext context = new SpringApplication(
                App.class).run("--server.port=0",
                "--spring.struts1.config"
                    + "=classpath:struts-config-custom-processor.xml")) {
            String base = baseUrl(context);
            HttpResponse<String> response =
                get(base + "/welcome.do?name=Custom");

            assertEquals(200, response.statusCode(), response.body());
            assertEquals("custom",
                response.headers().firstValue("X-Test-Processor").orElse(null),
                "The configured request processor must run");
            assertTrue(response.body().contains("form-name=Custom"),
                "The built-in lifecycle must continue after preprocess");
        }
    }

    @Test
    void tilesProcessorClassStarts() throws Exception {
        try (ConfigurableApplicationContext context = new SpringApplication(
                App.class).run("--server.port=0",
                "--spring.struts1.config"
                    + "=classpath:struts-config-tiles-processor.xml")) {
            String base = baseUrl(context);
            HttpResponse<String> response = get(base + "/welcome.do?name=Tiles");
            assertEquals(200, response.statusCode(), response.body());
            assertTrue(response.body().contains("form-name=Tiles"),
                "The configured Tiles processor class must start the engine");
        }
    }

    private static void resetInterceptors() {
        GLOBAL.reset();
        API.reset();
        DUPLICATE.reset();
        COMPLETIONS.set(new CountDownLatch(2));
    }

    private static final class CountingInterceptor
        implements HandlerInterceptor {

        private final AtomicInteger pre = new AtomicInteger();
        private final AtomicInteger post = new AtomicInteger();
        private final AtomicInteger after = new AtomicInteger();

        @Override
        public boolean preHandle(HttpServletRequest request,
            HttpServletResponse response, Object handler) {
            pre.incrementAndGet();
            return true;
        }

        @Override
        public void postHandle(HttpServletRequest request,
            HttpServletResponse response, Object handler,
            ModelAndView modelAndView) {
            post.incrementAndGet();
        }

        @Override
        public void afterCompletion(HttpServletRequest request,
            HttpServletResponse response, Object handler, Exception ex) {
            after.incrementAndGet();
            COMPLETIONS.get().countDown();
        }

        private void reset() {
            pre.set(0);
            post.set(0);
            after.set(0);
        }
    }

    private String baseUrl(ConfigurableApplicationContext context) {
        return "http://localhost:"
            + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    private HttpResponse<String> get(String url) throws Exception {
        return client.send(
            HttpRequest.newBuilder(URI.create(url)).GET().build(),
            HttpResponse.BodyHandlers.ofString());
    }
}
