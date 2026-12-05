package org.apache.struts.spring;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.web.servlet.HandlerAdapter;
import org.springframework.web.servlet.ModelAndView;

import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ControllerConfigValidator;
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

    private static final Logger log =
        LoggerFactory.getLogger(StrutsHandlerAdapter.class);

    /** Custom processors, one per module prefix. */
    private final Map<String, RequestProcessor> processors =
        new ConcurrentHashMap<>();

    public StrutsHandlerAdapter(ActionServlet actionServlet,
        StrutsInstanceResolver instanceResolver) {
        super(actionServlet, instanceResolver);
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
        processorFor(moduleConfig).process(request, response, mapping);
        return null;
    }

    /**
     * Return the processor serving the given module: this adapter for the
     * built-in classes, a cached per-module instance for a custom class.
     */
    private RequestProcessor processorFor(ModuleConfig moduleConfig)
        throws Exception {
        String className = moduleConfig.getControllerConfig()
            .getProcessorClass();
        if (ControllerConfigValidator.isBuiltInProcessorClass(className)) {
            return this;
        }
        className = className.trim();
        String prefix = moduleConfig.getPrefix();
        RequestProcessor processor = processors.get(prefix);
        if (processor != null) {
            return processor;
        }
        synchronized (processors) {
            processor = processors.get(prefix);
            if (processor == null) {
                processor = createProcessor(className, moduleConfig);
                processors.put(prefix, processor);
            }
        }
        return processor;
    }

    private RequestProcessor createProcessor(String className,
        ModuleConfig moduleConfig) throws ServletException {
        try {
            RequestProcessor processor = instanceResolver
                .createRequestProcessor(className);
            processor.init(actionServlet, moduleConfig, servletContext,
                instanceResolver);
            return processor;
        } catch (Exception e) {
            throw new ServletException("Failed to create request processor \""
                + className + "\" for " + describeModule(moduleConfig)
                + ": " + e.getMessage(), e);
        }
    }

    private String describeModule(ModuleConfig moduleConfig) {
        String prefix = moduleConfig.getPrefix();
        return (prefix == null || prefix.isEmpty())
            ? "the default module" : "module " + prefix;
    }

    /**
     * Destroy the custom processors created for modules. The adapter itself
     * is a Spring bean and follows the bean lifecycle.
     */
    @Override
    public void destroy() {
        super.destroy();
        for (RequestProcessor processor : processors.values()) {
            try {
                processor.destroy();
            } catch (Exception e) {
                log.error("Error destroying request processor {}",
                    processor.getClass().getName(), e);
            }
        }
        processors.clear();
    }
}
