package org.apache.struts.spring;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.web.context.ServletContextAware;
import org.springframework.web.servlet.HandlerAdapter;
import org.springframework.web.servlet.ModelAndView;

import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.util.ModuleUtils;

/**
 * Spring MVC handler adapter for an {@link ActionMapping} handler. It selects
 * the request processor of the request's module and delegates the whole
 * Struts 1 lifecycle to it. The adapter is not a processor itself: the
 * built-in processor is a separate collaborator, so either side can be
 * replaced and tested independently.
 */
public class StrutsHandlerAdapter
    implements HandlerAdapter, DisposableBean, ServletContextAware {

    private final ActionServlet actionServlet;

    private final RequestProcessor builtInProcessor;

    private final RequestProcessorRegistry processors;

    public StrutsHandlerAdapter(ActionServlet actionServlet,
        StrutsInstanceResolver instanceResolver) {
        this.actionServlet = actionServlet;
        this.builtInProcessor =
            new RequestProcessor(actionServlet, instanceResolver);
        this.processors = new RequestProcessorRegistry(builtInProcessor,
            actionServlet, instanceResolver);
    }

    @Override
    public void setServletContext(ServletContext servletContext) {
        builtInProcessor.setServletContext(servletContext);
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

    private ModuleConfig resolveModuleConfig(HttpServletRequest request,
        ActionMapping mapping) {
        ModuleConfig config = ModuleUtils.getInstance()
            .getModuleConfig(request);
        if (config == null) {
            config = mapping.getModuleConfig();
        }
        if (config == null) {
            config = actionServlet.getModuleConfig();
        }
        return config;
    }

    @Override
    public void destroy() {
        builtInProcessor.destroy();
        processors.destroy();
    }
}
