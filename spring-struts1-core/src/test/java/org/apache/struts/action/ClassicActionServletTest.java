package org.apache.struts.action;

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
 * Integration test of the classic web.xml deployment mode on Tomcat.
 */
class ClassicActionServletTest {

    private static TomcatTestServer server;

    @BeforeAll
    static void start() throws Exception {
        server = new TomcatTestServer(
            Path.of("src/test/resources/classic-webapp"), "/classic");
        server.start();
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    private HttpResponse<String> get(String path) throws Exception {
        return HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(
                URI.create(server.baseUrl() + path)).GET().build(),
            HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void classicWelcomeActionIsProcessed() throws Exception {
        HttpResponse<String> response = get("/Welcome.do");

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("Welcome classic"));
    }

    @Test
    void moduleRequestIsProcessed() throws Exception {
        HttpResponse<String> response = get("/admin/report.do");

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("Admin report"));
    }

    @Test
    void everyRegisteredServletMappingIsTried() throws Exception {
        HttpResponse<String> response = get("/action/Welcome");

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("Welcome classic"));
    }
}
