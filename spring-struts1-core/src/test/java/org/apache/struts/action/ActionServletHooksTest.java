package org.apache.struts.action;

import java.net.URL;
import java.util.List;

import jakarta.servlet.ServletException;

import org.apache.commons.digester.Digester;
import org.apache.commons.digester.Rule;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.mock.web.MockServletConfig;
import org.springframework.mock.web.MockServletContext;
import org.xml.sax.Attributes;

import org.apache.struts.Globals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Classic {@link ActionServlet} extension hooks: the retained digester takes
 * part in parsing, multiple configuration paths are resolved, and missing
 * resources fail startup.
 */
class ActionServletHooksTest {

    @Test
    void subclassDigesterRuleParticipatesInParsing() throws Exception {
        HookingServlet servlet = initializedServlet();

        assertTrue(servlet.digesterInitialized,
            "The servlet must create the digester through the hook");
        assertTrue(servlet.customRuleFired,
            "A rule added by the subclass must run while parsing");
        assertNotNull(servlet.getServletContext()
            .getAttribute(Globals.MODULE_KEY));
    }

    @Test
    void commaSeparatedPathsResolveToEveryResource() throws Exception {
        HookingServlet servlet = initializedServlet();

        List<URL> resolved = servlet.resolve(
            "/WEB-INF/struts-config.xml, /WEB-INF/struts-config-admin.xml");

        assertEquals(2, resolved.size());
    }

    @Test
    void missingResourceFailsResolution() throws Exception {
        HookingServlet servlet = initializedServlet();

        assertThrows(ServletException.class,
            () -> servlet.resolve("/WEB-INF/missing.xml"));
    }

    private HookingServlet initializedServlet() throws Exception {
        MockServletContext context = new MockServletContext(
            "classic-webapp", new DefaultResourceLoader());
        MockServletConfig config = new MockServletConfig(context);
        config.addInitParameter("config", "/WEB-INF/struts-config.xml");
        HookingServlet servlet = new HookingServlet();
        servlet.init(config);
        return servlet;
    }

    /** Exposes the protected hooks and records whether they ran. */
    static class HookingServlet extends ActionServlet {

        private static final long serialVersionUID = 1L;

        private boolean digesterInitialized;
        private boolean customRuleFired;

        @Override
        protected Digester initConfigDigester() throws ServletException {
            Digester digester = super.initConfigDigester();
            digesterInitialized = true;
            digester.addRule("struts-config", new Rule() {
                @Override
                public void begin(String namespace, String name,
                    Attributes attributes) {
                    customRuleFired = true;
                }
            });
            return digester;
        }

        List<URL> resolve(String paths) throws ServletException {
            return splitAndResolvePaths(paths);
        }
    }
}
