package org.apache.struts.action;

import java.io.IOException;
import java.io.Serializable;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.Globals;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.spring.StrutsInstanceResolver;
import org.apache.struts.util.ModuleUtils;

/**
 * Classic Struts 1 request-processor compatibility type. It extends the
 * engine processor, so a module that declares a subclass as
 * <code>processorClass</code> keeps the engine pipeline while the shared
 * hooks ({@code processRoles}, {@code processCachedMessages},
 * {@code processActionCreate}) remain overridable with the classic
 * signatures.
 *
 * <p>The classic {@code processForward}/{@code processInclude} hooks use the
 * opposite return convention (true means "continue", false means "handled")
 * and are therefore not bridged; use the engine hooks instead.</p>
 */
public class RequestProcessor
    extends org.apache.struts.spring.RequestProcessor
    implements Serializable {

    private static final long serialVersionUID = -6430999735913386425L;

    /** Include attribute holding the path info. */
    public static final String INCLUDE_PATH_INFO =
        "jakarta.servlet.include.path_info";

    /** Include attribute holding the servlet path. */
    public static final String INCLUDE_SERVLET_PATH =
        "jakarta.servlet.include.servlet_path";

    public RequestProcessor() {
        super();
    }

    /**
     * Initialize the classic processor for one module, deriving the context
     * and instance resolver from the servlet.
     */
    public void init(ActionServlet servlet, ModuleConfig moduleConfig)
        throws ServletException {
        super.init(servlet, moduleConfig, servlet.getServletContext(),
            servlet.getInstanceResolver());
    }

    /**
     * Initialize the classic processor for one module.
     */
    @Override
    public void init(ActionServlet actionServlet, ModuleConfig moduleConfig,
        ServletContext servletContext,
        StrutsInstanceResolver instanceResolver) {
        super.init(actionServlet, moduleConfig, servletContext,
            instanceResolver);
    }

    /**
     * Return the servlet that owns this processor.
     */
    public ActionServlet getServlet() {
        return actionServlet;
    }

    /**
     * Process one request through the engine pipeline, resolving the action
     * mapping from the request path first.
     */
    public void process(HttpServletRequest request,
        HttpServletResponse response) throws IOException, ServletException {
        ModuleUtils.getInstance().selectModule(request,
            actionServlet.getServletContext());
        ModuleConfig config = ModuleUtils.getInstance()
            .getModuleConfig(request);
        if (config == null) {
            config = moduleConfig;
        }
        ActionMapping mapping = actionServlet.findActionMapping(request,
            config);
        if (mapping == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            super.process(request, response, mapping);
        } catch (IOException | ServletException e) {
            throw e;
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    /**
     * Classic role hook, invoked by the engine pipeline.
     */
    @Override
    protected boolean processRoles(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping)
        throws Exception {
        return super.processRoles(request, response, mapping);
    }

    /**
     * Classic action-creation hook, invoked by the engine pipeline.
     */
    @Override
    protected Action processActionCreate(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping)
        throws Exception {
        return super.processActionCreate(request, response, mapping);
    }

    /**
     * Classic cached-message hook, invoked by the engine pipeline.
     */
    @Override
    protected void processCachedMessages(HttpServletRequest request,
        HttpServletResponse response) {
        super.processCachedMessages(request, response);
    }



    /**
     * The engine exposes the module configuration under the classic field
     * name; keep the servlet-context attribute visible for classic code.
     */
    protected String getServletMapping() {
        return (String) actionServlet.getServletContext()
            .getAttribute(Globals.SERVLET_KEY);
    }
}
