package demo;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.boot.web.server.servlet.ConfigurableServletWebServerFactory;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration coverage of the restored lifecycle behavior on a real
 * container: roles, unknown mapping, non-singleton actions, cancel and
 * selective populate/reset. A test filter supplies the role identity so the
 * container request's isUserInRole can be exercised without a real login.
 */
class LifecycleIntegrationTest {

    private static final Pattern INSTANCE =
        Pattern.compile("instance=(\\d+)");

    @SpringBootApplication
    static class App {

        @Bean
        WebServerFactoryCustomizer<ConfigurableServletWebServerFactory>
            lifecycleDocRoot() {
            return factory -> factory.setDocumentRoot(
                Path.of("src/main/webapp").toFile());
        }

        @Bean
        FilterRegistrationBean<Filter> roleFilter() {
            FilterRegistrationBean<Filter> registration =
                new FilterRegistrationBean<>();
            registration.setFilter((request, response, chain) -> {
                HttpServletRequest http = (HttpServletRequest) request;
                HttpServletRequestWrapper wrapper =
                    new HttpServletRequestWrapper(http) {
                        @Override
                        public boolean isUserInRole(String role) {
                            return "admin".equals(
                                http.getHeader("X-Role"));
                        }
                    };
                chain.doFilter(wrapper, response);
            });
            registration.addUrlPatterns("/*");
            registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
            return registration;
        }
    }

    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static ConfigurableApplicationContext context;

    private static String base;

    @BeforeAll
    static void start() {
        context = new SpringApplication(App.class).run(
            "--server.port=0",
            "--spring.struts1.config=classpath:struts-config-lifecycle.xml");
        base = "http://localhost:"
            + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @AfterAll
    static void stop() {
        if (context != null) {
            context.close();
        }
    }

    private HttpResponse<String> get(String path, String role)
        throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(
            URI.create(base + path));
        if (role != null) {
            builder.header("X-Role", role);
        }
        return CLIENT.send(builder.GET().build(),
            HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void missingRoleReturns403AndMatchingRoleRuns() throws Exception {
        HttpResponse<String> denied = get("/admin.do", null);
        assertEquals(403, denied.statusCode(), denied.body());

        HttpResponse<String> allowed = get("/admin.do", "admin");
        assertEquals(200, allowed.statusCode());
        assertTrue(allowed.body().contains("admin"));
    }

    @Test
    void unknownMappingHandlesUnmatchedPath() throws Exception {
        HttpResponse<String> response = get("/anything.do", null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("unknown"));
    }

    @Test
    void nonSingletonMappingCreatesFreshActions() throws Exception {
        String first = instance(get("/instance.do", null).body());
        String second = instance(get("/instance.do", null).body());
        assertNotEquals(first, second);
    }

    @Test
    void cancellableMappingSkipsValidationAndDeniedCancelFails()
        throws Exception {
        HttpResponse<String> allowed = get(
            "/cancel.do?org.apache.struts.taglib.html.CANCEL=true", null);
        assertEquals(200, allowed.statusCode(), allowed.body());
        assertTrue(allowed.body().contains("cancel"));

        HttpResponse<String> denied = get(
            "/cancelDenied.do?org.apache.struts.taglib.html.CANCEL=true",
            null);
        assertTrue(denied.statusCode() >= 500,
            "A non-cancellable cancel must fail: " + denied.statusCode());
        assertTrue(!denied.body().contains("cancel"));
    }

    @Test
    void selectorsControlPopulateAndReset() throws Exception {
        HttpResponse<String> none =
            get("/populateNone.do?name=Alice", null);
        assertEquals(200, none.statusCode());
        assertTrue(none.body().contains("name=null"),
            "populate=none must leave the form untouched: " + none.body());

        HttpResponse<String> all =
            get("/populateAll.do?name=Alice", null);
        assertEquals(200, all.statusCode());
        assertTrue(all.body().contains("name=Alice"),
            "populate=all must copy the request value: " + all.body());
    }

    private String instance(String body) {
        Matcher matcher = INSTANCE.matcher(body);
        assertTrue(matcher.find(), "Instance marker missing in: " + body);
        return matcher.group(1);
    }
}
