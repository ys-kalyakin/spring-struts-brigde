package org.apache.struts.spring;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.web.servlet.HandlerAdapter;
import org.springframework.web.servlet.ModelAndView;

import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ModuleConfig;

/**
 * Spring MVC handler adapter for an {@link ActionMapping} handler. It selects
 * the request processor of the request's module and delegates the whole
 * Struts 1 lifecycle to it: modules using the built-in processor classes run
 * this adapter itself; modules with a custom processor run their own
 * instance.
 */
public class StrutsHandlerAdapter extends RequestProcessor
    implements HandlerAdapter, DisposableBean {

    private final RequestProcessorRegistry processors;

    public StrutsHandlerAdapter(ActionServlet actionServlet,
        StrutsInstanceResolver instanceResolver) {
        super(actionServlet, instanceResolver);
        this.processors = new RequestProcessorRegistry(this, actionServlet,
            instanceResolver);
    }

    @Override
    public void setServletContext(ServletContext servletContext) {
        super.setServletContext(servletContext);
        processors.setServletContext(servletContext);
    }

    @Override
    public boolean supports(Object handler) {
        return handler instanceof ActionMapping;
    }

    @Override
    public ModelAndView handle(HttpServletRequest request,
        HttpServletResponse response, Object handler) throws Exception {
        ActionMapping mapping = (ActionMapping) handler;
        ModuleConfig moduleConfig = resolveModuleConfig(request, mapping);
        processors.getProcessor(moduleConfig).process(request, response,
            mapping);
        return null;
    }

    @Override
    public void destroy() {
        super.destroy();
        processors.destroy();
    }
}
