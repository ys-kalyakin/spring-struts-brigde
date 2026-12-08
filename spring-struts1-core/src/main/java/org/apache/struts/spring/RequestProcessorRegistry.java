package org.apache.struts.spring;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ControllerConfigValidator;
import org.apache.struts.config.ModuleConfig;

/**
 * Creates and caches the request processor of each module. The Spring MVC
 * adapter and the classic {@link ActionServlet} share this registry so both
 * deployment modes use the same lifecycle implementation.
 */
public class RequestProcessorRegistry {

    private static final Logger log =
        LoggerFactory.getLogger(RequestProcessorRegistry.class);

    private final RequestProcessor builtIn;

    private final ActionServlet actionServlet;

    private final StrutsInstanceResolver instanceResolver;

    private ServletContext servletContext;

    private final Map<String, RequestProcessor> processors =
        new ConcurrentHashMap<>();

    /**
     * @param builtIn the processor to use for built-in modules, or null to
     *        create an engine processor per built-in module
     */
    public RequestProcessorRegistry(RequestProcessor builtIn,
        ActionServlet actionServlet,
        StrutsInstanceResolver instanceResolver) {
        this.builtIn = builtIn;
        this.actionServlet = actionServlet;
        this.instanceResolver = instanceResolver;
    }

    public void setServletContext(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    /**
     * Return the processor serving the given module, creating and
     * initializing it on first use.
     */
    public RequestProcessor getProcessor(ModuleConfig moduleConfig)
        throws Exception {
        String className = moduleConfig.getControllerConfig()
            .getProcessorClass();
        String prefix = moduleConfig.getPrefix();
        if (ControllerConfigValidator.isBuiltInProcessorClass(className)) {
            if (builtIn != null) {
                return builtIn;
            }
            return processors.computeIfAbsent(prefix,
                key -> createBuiltInProcessor(moduleConfig));
        }

        className = className.trim();
        RequestProcessor existing = processors.get(prefix);
        if (existing != null) {
            return existing;
        }
        synchronized (processors) {
            existing = processors.get(prefix);
            if (existing == null) {
                existing = createProcessor(className, moduleConfig);
                processors.put(prefix, existing);
            }
            return existing;
        }
    }

    private RequestProcessor createBuiltInProcessor(
        ModuleConfig moduleConfig) {
        RequestProcessor processor =
            new org.apache.struts.action.RequestProcessor();
        processor.init(actionServlet, moduleConfig, servletContext,
            instanceResolver);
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
     * Destroy the custom processors created for modules. The built-in
     * processor belongs to its owner and is not destroyed here.
     */
    public void destroy() {
        for (RequestProcessor processor : processors.values()) {
            if (processor == builtIn) {
                continue;
            }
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
