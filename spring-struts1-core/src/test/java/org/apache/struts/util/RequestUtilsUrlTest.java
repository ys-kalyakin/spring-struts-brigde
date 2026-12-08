package org.apache.struts.util;

import java.net.URL;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import org.apache.struts.Globals;
import org.apache.struts.config.ActionConfig;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for the RequestUtils URL helpers.
 */
class RequestUtilsUrlTest {

    private MockHttpServletRequest request(String contextPath) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setScheme("https");
        request.setServerName("example.org");
        request.setServerPort(8443);
        request.setContextPath(contextPath);
        return request;
    }

    private ActionConfig action(String path) {
        ActionConfig action = new ActionConfig();
        action.setPath(path);
        return action;
    }

    @Test
    void absoluteUrlIncludesServerAndContextPath() throws Exception {
        URL url = RequestUtils.absoluteURL(request("/app"), "/page.jsp");

        assertEquals("https://example.org:8443/app/page.jsp",
            url.toString());
    }

    @Test
    void serverUrlIncludesSchemeServerAndPort() throws Exception {
        assertEquals("https://example.org:8443",
            RequestUtils.serverURL(request("/app")).toString());
    }

    @Test
    void actionUrlUsesExtensionMapping() {
        MockHttpServletRequest request = request("/app");
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        request.setAttribute(Globals.MODULE_KEY, module);

        assertEquals("/Welcome.do",
            RequestUtils.actionURL(request, action("/Welcome"), "*.do"));
    }

    @Test
    void actionUrlIncludesModulePrefix() {
        MockHttpServletRequest request = request("/app");
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("/admin");
        request.setAttribute(Globals.MODULE_KEY, module);

        assertEquals("/admin/Welcome.do",
            RequestUtils.actionURL(request, action("/Welcome"), "*.do"));
    }

    @Test
    void actionUrlUsesPathMapping() {
        MockHttpServletRequest request = request("/app");
        request.setAttribute(Globals.MODULE_KEY,
            ModuleConfigFactory.createFactory().createModuleConfig(""));

        assertEquals("/action/Welcome",
            RequestUtils.actionURL(request, action("/Welcome"), "/action/*"));
    }

    @Test
    void printableUrlDropsEmptyHostAndKeepsReference() throws Exception {
        assertEquals("file:/tmp/page.jsp#top",
            RequestUtils.printableURL(
                new URL("file", "", "/tmp/page.jsp#top")));
        assertEquals("https://example.org/page.jsp",
            RequestUtils.printableURL(
                new URL("https://example.org/page.jsp")));
    }
}
