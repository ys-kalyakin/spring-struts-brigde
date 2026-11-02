package app;

import jakarta.servlet.ServletException;

import org.apache.struts.config.ModuleConfig;

import org.apache.struts.action.ActionServlet;
import org.apache.struts.action.PlugIn;

/**
 * Simple plugin that records its lifecycle in the servlet context so the
 * integration run can verify init/destroy. Configured in struts-config.xml
 * alongside the ValidatorPlugIn (which is exercised on its own by the
 * welcome-form validation flow).
 */
public class TestPlugin implements PlugIn {

    @Override
    public void init(ActionServlet servlet, ModuleConfig config) throws ServletException {
        servlet.getServletContext().setAttribute("blank.plugin.init", "true");
    }

    @Override
    public void destroy() {
        // nothing to release
    }
}
