package org.apache.struts.spring.it;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.apache.struts.spring.testsupport.TomcatTestServer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration test of handler-mapping precedence: the engine shares one
 * <code>DispatcherServlet</code> with a REST controller and a catch-all
 * <code>/**</code> resource handler. Action paths must reach the engine,
 * while REST paths stay with Spring MVC.
 */
class HandlerMappingPrecedenceTest {

    static TomcatTestServer server;

    @BeforeAll
    static void startTomcat() throws Exception {
        server = new TomcatTestServer(Path.of("src/test/webapp-coexist"),
            "/coexist");
        server.start();
    }

    @AfterAll
    static void stopTomcat() {
        server.close();
    }

    static HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
            URI.create(server.baseUrl() + path)).build();
        return HttpClient.newHttpClient().send(request,
            HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void actionRoutesBeforeCatchAllResourceHandler() throws Exception {
        HttpResponse<String> response = get("/Plain.do");

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("plain-ok:/Plain"),
            "The resource handler must not consume the action request: "
                + response.body());
    }

    @Test
    void restControllerRemainsReachable() throws Exception {
        HttpResponse<String> response = get("/api/ping");

        assertEquals(200, response.statusCode(), response.body());
        assertEquals("pong", response.body(),
            "Paths outside the Struts mapping stay with Spring MVC");
    }

    @Test
    void unknownActionStillReturns404() throws Exception {
        assertEquals(404, get("/Missing.do").statusCode());
    }
}
