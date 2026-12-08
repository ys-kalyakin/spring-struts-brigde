package org.apache.struts.action;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.UnavailableException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.commons.beanutils.BeanUtils;
import org.apache.commons.digester.Digester;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.MessageSource;
import org.springframework.web.context.support.WebApplicationContextUtils;

import org.apache.struts.Globals;
import org.apache.struts.config.ActionConfig;
import org.apache.struts.config.ActionConfigValidator;
import org.apache.struts.config.ControllerConfig;
import org.apache.struts.config.ControllerConfigValidator;
import org.apache.struts.config.ExceptionConfig;
import org.apache.struts.config.FormBeanConfig;
import org.apache.struts.config.FormPropertyConfig;
import org.apache.struts.config.ForwardConfig;
import org.apache.struts.config.MessageResourcesConfig;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;
import org.apache.struts.config.ModuleConfigPostProcessor;
import org.apache.struts.config.PlugInConfig;
import org.apache.struts.config.StrutsConfigParser;
import org.apache.struts.config.UnsupportedActionConfigException;
import org.apache.struts.config.UnsupportedControllerConfigException;
import org.apache.struts.spring.EnvironmentServletConfig;
import org.apache.struts.spring.RequestProcessorRegistry;
import org.apache.struts.spring.StrutsInstanceResolver;
import org.apache.struts.spring.StrutsMessageSource;
import org.apache.struts.util.MessageResources;
import org.apache.struts.util.MessageResourcesFactory;
import org.apache.struts.util.ModuleUtils;
import org.apache.struts.util.PropertyMessageResources;
import org.apache.struts.util.RequestUtils;

/**
 * <p><strong>ActionServlet</strong> is the facade of compatibility with
 * legacy Struts 1 code. Request processing itself is performed by the Spring
 * MVC engine ({@code StrutsHandlerMapping} + {@code StrutsHandlerAdapter});
 * the servlet owns the parsed {@link ModuleConfig}, initializes
 * <code>MessageResources</code> and <code>PlugIn</code> instances at startup,
 * and exposes the classic init-param contract (notably <code>config</code>).</p>
 *
 * <p>The servlet may be initialized either by the servlet container (when
 * registered in web.xml) or by the engine (as a Spring bean), in which case
 * it receives the init-params of the front <code>DispatcherServlet</code>.</p>
 */
public class ActionServlet extends HttpServlet
    implements ApplicationContextAware, DisposableBean {

    private static final long serialVersionUID = 1L;

    private static final Logger log =
        LoggerFactory.getLogger(ActionServlet.class);

    /** Comma-separated list of configuration resources (init-param <code>config</code>). */
    protected String config = "/WEB-INF/struts-config.xml";

    /** Should the Digester validate the configuration XML against its DTD? */
    protected boolean validating = true;

    /** The retained configuration digester, created by the classic hook. */
    protected Digester configDigester;

    /**
     * Default request processor class for modules that do not declare an
     * explicit custom <code>processorClass</code>.
     */
    protected String defaultProcessorClass;

    /** The parsed module configurations, keyed by prefix (default module: ""). */
    protected Map<String, ModuleConfig> moduleConfigs = new HashMap<>();

    /** The initialized plugin instances, in registration order. */
    protected List<PlugIn> plugIns = new ArrayList<>();

    /** The initialized plugin instances per module prefix. */
    private final Map<String, List<PlugIn>> modulePlugInsByPrefix =
        new HashMap<>();

    /** The Spring context (used to resolve plugin beans and message resources). */
    protected transient ApplicationContext applicationContext;

    /** Optional resolver shared with the Spring-managed engine beans. */
    protected transient StrutsInstanceResolver instanceResolver;

    /** Guard against double initialization (container + engine initializer). */
    private boolean initialized;

    /** The servlet name from the deployment descriptor. */
    protected String servletName;

    /** The first servlet mapping used by classic URL construction. */
    protected String servletMapping = "*.do";

    /** All servlet mappings used by classic request processing. */
    protected List<String> servletMappings = new ArrayList<>();

    /** Per-module processor cache shared with the Spring MVC adapter. */
    protected RequestProcessorRegistry requestProcessorRegistry;

    /**
     * The Spring application context this facade was created in (used to
     * resolve handler beans and extension hooks).
     */
    public ApplicationContext getApplicationContext() {
        return applicationContext;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    /**
     * Set the default request processor class applied to modules that do not
     * declare an explicit custom class in their configuration.
     */
    public void setDefaultProcessorClass(String defaultProcessorClass) {
        this.defaultProcessorClass = defaultProcessorClass;
    }

    public String getDefaultProcessorClass() {
        return defaultProcessorClass;
    }

    public void setInstanceResolver(StrutsInstanceResolver instanceResolver) {
        this.instanceResolver = instanceResolver;
    }

    public StrutsInstanceResolver getInstanceResolver() {
        return instanceResolver;
    }

    /**
     * Initialize this servlet with the given configuration (skipped when
     * already initialized).
     */
    @Override
    public void init(jakarta.servlet.ServletConfig servletConfig)
        throws ServletException {
        if (initialized) {
            return;
        }
        super.init(servletConfig);
        initialized = true;
    }

    /**
     * Initialize this servlet: read init-params, parse the configuration,
     * initialize message resources and plugins.
     */
    @Override
    public void init() throws ServletException {
        initInternal();
        initOther();
        initServlet();
        getServletContext().setAttribute(Globals.ACTION_SERVLET_KEY, this);
        initModuleConfig();
        getServletContext().setAttribute(Globals.MODULE_KEY, defaultModule());
        if (log.isDebugEnabled()) {
            log.debug("ActionServlet initialized with config={}", config);
        }
    }

    /**
     * Gracefully shut down this servlet, releasing plugin resources in
     * reverse registration order.
     */
    @Override
    public void destroy() {
        if (requestProcessorRegistry != null) {
            requestProcessorRegistry.destroy();
            requestProcessorRegistry = null;
        }
        destroyModules();
        for (int i = plugIns.size() - 1; i >= 0; i--) {
            try {
                plugIns.get(i).destroy();
            } catch (Throwable e) {
                log.error("Error destroying plugin {}",
                    plugInClassName(plugIns.get(i)), e);
            }
        }
        plugIns.clear();
        destroyConfigDigester();
    }

    /**
     * Classic hook for subclasses that release module resources.
     */
    protected void destroyModules() {
        // No module resources by default.
    }

    /**
     * Classic hook for subclasses that own a configuration digester.
     */
    protected void destroyConfigDigester() {
        configDigester = null;
    }

    /**
     * Return the configuration digester, creating it through the classic
     * extension point on first use. Subclasses may override this method to
     * add rules or replace the digester entirely.
     */
    protected Digester initConfigDigester() throws ServletException {
        if (configDigester == null) {
            configDigester = StrutsConfigParser.createDigester(validating);
        }
        return configDigester;
    }

    /**
     * Classic initialization hook called before the modules are parsed.
     */
    protected void initOther() throws ServletException {
        // No classic initialization beyond the init-params.
    }

    /**
     * Discover the servlet mapping from the container registration. The
     * first mapping is used for classic URL construction; the engine's
     * handler mapping still supports all configured patterns in Boot mode.
     */
    protected void initServlet() throws ServletException {
        servletName = getServletName();
        servletMappings.clear();
        ServletRegistration registration = getServletContext()
            .getServletRegistration(servletName);
        if (registration != null) {
            for (String mapping : registration.getMappings()) {
                addServletMapping(servletName, mapping);
            }
        }
        if (servletMappings.isEmpty()) {
            servletMappings.add("*.do");
        }
        servletMapping = servletMappings.get(0);
        getServletContext().setAttribute(Globals.SERVLET_KEY, servletMapping);
    }

    /**
     * Remember a servlet mapping declared for this servlet.
     */
    public void addServletMapping(String servletName, String urlPattern) {
        if (servletName == null || urlPattern == null) {
            return;
        }
        if (servletName.equals(this.servletName)
            && !servletMappings.contains(urlPattern)) {
            servletMappings.add(urlPattern);
            if (servletMapping == null) {
                servletMapping = urlPattern;
            }
        }
    }

    private String plugInClassName(PlugIn plugin) {
        return (plugin == null) ? "null" : plugin.getClass().getName();
    }

    /**
     * The internal <code>MessageResources</code> of the engine, exposed by
     * the classic <code>getInternal()</code> accessor.
     */
    protected MessageResources internal = null;

    /**
     * The name of the framework resources bundle (classic default).
     */
    protected String internalName = "org.apache.struts.action.ActionResources";

    /**
     * Gracefully shut down the internal resources (classic
     * <code>destroyInternal</code> counterpart).
     */
    public void destroyInternal() {
        internal = null;
    }

    /**
     * Return the <code>MessageResources</code> instance containing our
     * internal message strings.
     */
    public MessageResources getInternal() {
        return internal;
    }

    /**
     * Read the engine init-params: <code>config</code> and <code>validating</code>,
     * and load the internal message resources.
     */
    protected void initInternal() throws ServletException {
        String value = getInitParameter("config");
        if (value != null) {
            config = value;
        }
        value = getInitParameter("validating");
        if (value != null) {
            validating = Boolean.parseBoolean(value);
        }
        value = getInitParameter("internal");
        if (value != null) {
            internalName = value;
        }
        internal = MessageResources.getMessageResources(internalName);
    }

    /**
     * Parse the configuration resources named by the <code>config</code>
     * init-param (a comma-separated list), merging them into the default
     * module configuration. A missing or unparsable file fails startup with
     * the file name in the error.
     */
    protected void initModuleConfig() throws ServletException {
        initModuleConfigFactory();
        initModuleConfig("", config);
        jakarta.servlet.ServletConfig servletConfig = getServletConfig();
        java.util.Enumeration<String> names = servletConfig.getInitParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            if (name.startsWith("config/")) {
                String prefix = "/" + name.substring("config/".length());
                initModuleConfig(prefix, servletConfig.getInitParameter(name));
            }
        }

        initModulePrefixes(getServletContext());
    }

    /**
     * Initialize the module configuration factory. Retained as a classic
     * subclass hook; the default uses the static factory.
     */
    protected void initModuleConfigFactory() {
        // The engine uses ModuleConfigFactory.createFactory().
    }

    /**
     * Initialize the module prefixes in the servlet context.
     */
    protected void initModulePrefixes(ServletContext context) {
        context.setAttribute(Globals.MODULE_PREFIXES_KEY,
            moduleConfigs.keySet().stream()
                .filter(prefix -> !prefix.isEmpty())
                .sorted()
                .toArray(String[]::new));
    }

    /**
     * Initialize the form-bean extensions of a module.
     */
    protected void initModuleFormBeans(ModuleConfig config)
        throws ServletException {
        for (FormBeanConfig beanConfig : config.findFormBeanConfigs()) {
            postProcessConfig(beanConfig, config, true);
            processFormBeanExtension(beanConfig, config);
            postProcessConfig(beanConfig, config, false);
        }
    }

    /**
     * Initialize the global forward extensions of a module.
     */
    protected void initModuleForwards(ModuleConfig config)
        throws ServletException {
        for (ForwardConfig forwardConfig : config.findForwardConfigs()) {
            postProcessConfig(forwardConfig, config, true);
            processForwardExtension(forwardConfig, config, null);
            postProcessConfig(forwardConfig, config, false);
        }
    }

    /**
     * Initialize the global exception extensions of a module.
     */
    protected void initModuleExceptionConfigs(ModuleConfig config)
        throws ServletException {
        for (ExceptionConfig exceptionConfig : config.findExceptionConfigs()) {
            postProcessConfig(exceptionConfig, config, true);
            processExceptionExtension(exceptionConfig, config, null);
            postProcessConfig(exceptionConfig, config, false);
        }
    }

    /**
     * Initialize the action extensions of a module.
     */
    protected void initModuleActions(ModuleConfig config)
        throws ServletException {
        for (ActionConfig actionConfig : config.findActionConfigs()) {
            postProcessConfig(actionConfig, config, true);
            processActionConfigExtension(actionConfig, config);
            postProcessConfig(actionConfig, config, false);
        }
    }

    /**
     * Invoke the module's post-processor plugins for one configuration
     * object before or after its extension processing.
     */
    protected void postProcessConfig(org.apache.struts.config.BaseConfig config,
        ModuleConfig moduleConfig, boolean before) {
        for (PlugIn plugin : modulePlugInsByPrefix
            .getOrDefault(moduleConfig.getPrefix(), List.of())) {
            if (plugin instanceof ModuleConfigPostProcessor processor) {
                if (before) {
                    processor.postProcessBeforeInitialization(config,
                        moduleConfig);
                } else {
                    processor.postProcessAfterInitialization(config,
                        moduleConfig);
                }
            }
        }
    }

    /**
     * Invoke the module-level post-processor plugins.
     */
    protected void postProcessConfig(ModuleConfig moduleConfig) {
        for (PlugIn plugin : modulePlugInsByPrefix
            .getOrDefault(moduleConfig.getPrefix(), List.of())) {
            if (plugin instanceof ModuleConfigPostProcessor processor) {
                processor.postProcessAfterInitialization(moduleConfig);
            }
        }
    }

    /**
     * Parse the comma-separated list of configuration files for one module
     * with the given prefix. A missing or unparsable file fails startup with
     * the file name in the error.
     */
    protected void initModuleConfig(String prefix, String configValue)
        throws ServletException {
        ModuleConfigFactory factoryObject = ModuleConfigFactory.createFactory();
        ModuleConfig mconfig = factoryObject.createModuleConfig(prefix);

        for (URL url : splitAndResolvePaths(configValue)) {
            parseModuleConfigFile(url, mconfig);
        }

        applyDefaultProcessorClass(mconfig);
        validateControllerConfig(mconfig);
        validateActionConfig(mconfig);

        // Plugins must exist before post-processing and extension hooks.
        initModuleMessageResources(mconfig);
        initModulePlugIns(mconfig);

        // Process config inheritance ("extends") before freezing: form
        // beans, then global forwards/exceptions, then actions (whose local
        // forwards/exceptions are processed in cascade).
        initModuleFormBeans(mconfig);
        initModuleForwards(mconfig);
        initModuleExceptionConfigs(mconfig);
        initModuleActions(mconfig);
        postProcessConfig(mconfig);

        mconfig.freeze();
        moduleConfigs.put(prefix, mconfig);
        getServletContext().setAttribute(Globals.MODULE_KEY + prefix, mconfig);
    }

    /**
     * Apply the configured default processor class when the module did not
     * choose a custom one. The classic default and an empty value mean "not
     * customized"; Tiles and custom classes keep their declared value.
     */
    private void applyDefaultProcessorClass(ModuleConfig mconfig) {
        if (defaultProcessorClass == null
            || defaultProcessorClass.isBlank()) {
            return;
        }
        ControllerConfig controller = mconfig.getControllerConfig();
        String current = controller.getProcessorClass();
        if (current == null || current.isBlank()
            || "org.apache.struts.action.RequestProcessor".equals(
                current.trim())) {
            controller.setProcessorClass(defaultProcessorClass);
        }
    }

    /**
     * Resolve a comma-separated list of configuration resources through the
     * Boot environment adapter, the servlet context and the class loader, as
     * the reference does. Subclasses may override to customize resolution.
     */
    protected List<URL> splitAndResolvePaths(String paths)
        throws ServletException {
        List<URL> resolved = new ArrayList<>();
        if (paths == null) {
            return resolved;
        }

        for (String raw : paths.split("\\s*,\\s*")) {
            String path = raw.trim();
            if (path.isEmpty()) {
                continue;
            }
            try {
                URL url = null;
                if (getServletConfig()
                    instanceof EnvironmentServletConfig envConfig) {
                    url = envConfig.resolveResource(path);
                }
                if (url == null && path.startsWith("/")) {
                    url = getServletContext().getResource(path);
                }
                if (url != null) {
                    resolved.add(url);
                    continue;
                }

                ClassLoader loader =
                    Thread.currentThread().getContextClassLoader();
                if (loader == null) {
                    loader = getClass().getClassLoader();
                }
                Enumeration<URL> resources = loader.getResources(path);
                if (!resources.hasMoreElements()) {
                    throw new UnavailableException(
                        "Missing configuration resource " + path);
                }
                while (resources.hasMoreElements()) {
                    resolved.add(resources.nextElement());
                }
            } catch (java.net.MalformedURLException e) {
                throw new ServletException(
                    "Malformed configuration resource path " + path, e);
            } catch (IOException e) {
                throw new ServletException(
                    "Cannot resolve configuration resource " + path, e);
            }
        }

        return resolved;
    }

    /**
     * Parse a single configuration file into the given module configuration.
     */
    protected void parseModuleConfigFile(URL url, ModuleConfig mconfig)
        throws ServletException {
        Digester digester = initConfigDigester();
        digester.push(mconfig);
        try {
            digester.parse(url);
        } catch (Exception e) {
            throw new ServletException(
                "Cannot parse configuration resource " + url, e);
        } finally {
            digester.clear();
        }
    }

    /**
     * Validate the module's controller configuration against the controller
     * properties this engine implements, failing startup with an actionable
     * error for settings that would be silently skipped.
     */
    protected void validateControllerConfig(ModuleConfig mconfig)
        throws ServletException {
        try {
            ControllerConfigValidator.validate(mconfig);
        } catch (UnsupportedControllerConfigException e) {
            throw new ServletException(e.getMessage(), e);
        }
    }

    /**
     * Validate action-level configuration against the behavior this engine
     * implements, failing startup for silently unsupported settings.
     */
    protected void validateActionConfig(ModuleConfig mconfig)
        throws ServletException {
        try {
            ActionConfigValidator.validate(mconfig);
        } catch (UnsupportedActionConfigException e) {
            throw new ServletException(e.getMessage(), e);
        }
    }

    // ------------------------------------------------- config inheritance

    /**
     * Extend the form bean's configuration as necessary.
     */
    protected void processFormBeanExtension(FormBeanConfig beanConfig,
        ModuleConfig moduleConfig) throws ServletException {
        try {
            if (!beanConfig.isExtensionProcessed()) {
                log.debug("Processing extensions for '{}'",
                    beanConfig.getName());

                beanConfig =
                    processFormBeanConfigClass(beanConfig, moduleConfig);

                beanConfig.processExtends(moduleConfig);
            }
        } catch (ServletException e) {
            throw e;
        } catch (Exception e) {
            handleGeneralExtensionException("FormBeanConfig",
                beanConfig.getName(), e);
        }
    }

    /**
     * Checks if the current beanConfig is using the correct class based on
     * the class of its ancestor form bean config.
     */
    protected FormBeanConfig processFormBeanConfigClass(
        FormBeanConfig beanConfig, ModuleConfig moduleConfig)
        throws ServletException {
        String ancestor = beanConfig.getExtends();

        if (ancestor == null) {
            // Nothing to do, then
            return beanConfig;
        }

        // Make sure that this bean is of the right class
        FormBeanConfig baseConfig = moduleConfig.findFormBeanConfig(ancestor);

        if (baseConfig == null) {
            throw new UnavailableException("Unable to find " + "form bean '"
                + ancestor + "' to extend.");
        }

        // Was our bean's class overridden already?
        if (beanConfig.getClass().equals(FormBeanConfig.class)) {
            // Ensure that our bean is using the correct class
            if (!baseConfig.getClass().equals(beanConfig.getClass())) {
                // Replace the bean with an instance of the correct class
                FormBeanConfig newBeanConfig = null;
                String baseConfigClassName = baseConfig.getClass().getName();

                try {
                    newBeanConfig =
                        (FormBeanConfig) RequestUtils.applicationInstance(baseConfigClassName);

                    // copy the values
                    BeanUtils.copyProperties(newBeanConfig, beanConfig);

                    FormPropertyConfig[] fpc =
                        beanConfig.findFormPropertyConfigs();

                    for (FormPropertyConfig element : fpc) {
                        newBeanConfig.addFormPropertyConfig(element);
                    }
                } catch (Exception e) {
                    handleCreationException(baseConfigClassName, e);
                }

                // replace beanConfig with newBeanConfig
                moduleConfig.removeFormBeanConfig(beanConfig);
                moduleConfig.addFormBeanConfig(newBeanConfig);
                beanConfig = newBeanConfig;
            }
        }

        return beanConfig;
    }

    /**
     * Extend the forward's configuration as necessary. If actionConfig is
     * provided, the forwardConfig is processed as part of that actionConfig;
     * otherwise it is processed as a global forward.
     */
    protected void processForwardExtension(ForwardConfig forwardConfig,
        ModuleConfig moduleConfig, ActionConfig actionConfig)
        throws ServletException {
        try {
            if (!forwardConfig.isExtensionProcessed()) {
                log.debug("Processing extensions for '{}'",
                    forwardConfig.getName());

                forwardConfig =
                    processForwardConfigClass(forwardConfig, moduleConfig,
                        actionConfig);

                forwardConfig.processExtends(moduleConfig, actionConfig);
            }
        } catch (ServletException e) {
            throw e;
        } catch (Exception e) {
            handleGeneralExtensionException("Forward",
                forwardConfig.getName(), e);
        }
    }

    /**
     * Checks if the current forwardConfig is using the correct class based
     * on the class of its configuration ancestor.
     */
    protected ForwardConfig processForwardConfigClass(
        ForwardConfig forwardConfig, ModuleConfig moduleConfig,
        ActionConfig actionConfig) throws ServletException {
        String ancestor = forwardConfig.getExtends();

        if (ancestor == null) {
            // Nothing to do, then
            return forwardConfig;
        }

        // Make sure that this config is of the right class
        ForwardConfig baseConfig = null;
        if (actionConfig != null) {
            // Look for this in the actionConfig
            baseConfig = actionConfig.findForwardConfig(ancestor);
        }

        if (baseConfig == null) {
            // Either this is a forwardConfig that inherits a global config,
            //  or actionConfig is null
            baseConfig = moduleConfig.findForwardConfig(ancestor);
        }

        if (baseConfig == null) {
            throw new UnavailableException("Unable to find " + "forward '"
                + ancestor + "' to extend.");
        }

        // Was our forwards's class overridden already?
        if (forwardConfig.getClass().equals(ActionForward.class)) {
            // Ensure that our forward is using the correct class
            if (!baseConfig.getClass().equals(forwardConfig.getClass())) {
                // Replace the config with an instance of the correct class
                ForwardConfig newForwardConfig = null;
                String baseConfigClassName = baseConfig.getClass().getName();

                try {
                    newForwardConfig =
                        (ForwardConfig) RequestUtils.applicationInstance(
                                baseConfigClassName);

                    // copy the values
                    BeanUtils.copyProperties(newForwardConfig, forwardConfig);
                } catch (Exception e) {
                    handleCreationException(baseConfigClassName, e);
                }

                // replace forwardConfig with newForwardConfig
                if (actionConfig != null) {
                    actionConfig.removeForwardConfig(forwardConfig);
                    actionConfig.addForwardConfig(newForwardConfig);
                } else {
                    moduleConfig.removeForwardConfig(forwardConfig);
                    moduleConfig.addForwardConfig(newForwardConfig);
                }
                forwardConfig = newForwardConfig;
            }
        }

        return forwardConfig;
    }

    /**
     * Extend the exception's configuration as necessary. If actionConfig is
     * provided, the exceptionConfig is processed as part of that actionConfig;
     * otherwise it is processed as a global exception handler.
     */
    protected void processExceptionExtension(ExceptionConfig exceptionConfig,
        ModuleConfig moduleConfig, ActionConfig actionConfig)
        throws ServletException {
        try {
            if (!exceptionConfig.isExtensionProcessed()) {
                log.debug("Processing extensions for '{}'",
                    exceptionConfig.getType());

                exceptionConfig =
                    processExceptionConfigClass(exceptionConfig, moduleConfig,
                        actionConfig);

                exceptionConfig.processExtends(moduleConfig, actionConfig);
            }
        } catch (ServletException e) {
            throw e;
        } catch (Exception e) {
            handleGeneralExtensionException("Exception",
                exceptionConfig.getType(), e);
        }
    }

    /**
     * Checks if the current exceptionConfig is using the correct class based
     * on the class of its configuration ancestor.
     */
    protected ExceptionConfig processExceptionConfigClass(
        ExceptionConfig exceptionConfig, ModuleConfig moduleConfig,
        ActionConfig actionConfig) throws ServletException {
        String ancestor = exceptionConfig.getExtends();

        if (ancestor == null) {
            // Nothing to do, then
            return exceptionConfig;
        }

        // Make sure that this config is of the right class
        ExceptionConfig baseConfig = null;
        if (actionConfig != null) {
            baseConfig = actionConfig.findExceptionConfig(ancestor);
        }

        if (baseConfig == null) {
            // This means either there's no actionConfig anyway, or the
            // ancestor is not defined within the action.
            baseConfig = moduleConfig.findExceptionConfig(ancestor);
        }

        if (baseConfig == null) {
            throw new UnavailableException("Unable to find "
                + "exception config '" + ancestor + "' to extend.");
        }

        // Was our config's class overridden already?
        if (exceptionConfig.getClass().equals(ExceptionConfig.class)) {
            // Ensure that our config is using the correct class
            if (!baseConfig.getClass().equals(exceptionConfig.getClass())) {
                // Replace the config with an instance of the correct class
                ExceptionConfig newExceptionConfig = null;
                String baseConfigClassName = baseConfig.getClass().getName();

                try {
                    newExceptionConfig =
                        (ExceptionConfig) RequestUtils.applicationInstance(
                            baseConfigClassName);

                    // copy the values
                    BeanUtils.copyProperties(newExceptionConfig,
                        exceptionConfig);
                } catch (Exception e) {
                    handleCreationException(baseConfigClassName, e);
                }

                // replace exceptionConfig with newExceptionConfig
                if (actionConfig != null) {
                    actionConfig.removeExceptionConfig(exceptionConfig);
                    actionConfig.addExceptionConfig(newExceptionConfig);
                } else {
                    moduleConfig.removeExceptionConfig(exceptionConfig);
                    moduleConfig.addExceptionConfig(newExceptionConfig);
                }
                exceptionConfig = newExceptionConfig;
            }
        }

        return exceptionConfig;
    }

    /**
     * Extend the action's configuration as necessary, then process any
     * extensions declared by its local forwards and exception handlers.
     */
    protected void processActionConfigExtension(ActionConfig actionConfig,
        ModuleConfig moduleConfig) throws ServletException {
        try {
            if (!actionConfig.isExtensionProcessed()) {
                log.debug("Processing extensions for '{}'",
                    actionConfig.getPath());

                actionConfig =
                    processActionConfigClass(actionConfig, moduleConfig);

                actionConfig.processExtends(moduleConfig);
            }

            // Process forwards extensions.
            ForwardConfig[] forwards = actionConfig.findForwardConfigs();
            for (ForwardConfig forward : forwards) {
                processForwardExtension(forward, moduleConfig, actionConfig);
            }

            // Process exception extensions.
            ExceptionConfig[] exceptions = actionConfig.findExceptionConfigs();
            for (ExceptionConfig exception : exceptions) {
                processExceptionExtension(exception, moduleConfig,
                    actionConfig);
            }
        } catch (ServletException e) {
            throw e;
        } catch (Exception e) {
            handleGeneralExtensionException("Action", actionConfig.getPath(),
                e);
        }
    }

    /**
     * Checks if the current actionConfig is using the correct class based
     * on the class of its ancestor ActionConfig.
     */
    protected ActionConfig processActionConfigClass(ActionConfig actionConfig,
        ModuleConfig moduleConfig) throws ServletException {
        String ancestor = actionConfig.getExtends();

        if (ancestor == null) {
            // Nothing to do, then
            return actionConfig;
        }

        // Make sure that this config is of the right class
        ActionConfig baseConfig = moduleConfig.findActionConfig(ancestor);
        if (baseConfig == null) {
            baseConfig = moduleConfig.findActionConfigId(ancestor);
        }

        if (baseConfig == null) {
            throw new UnavailableException("Unable to find "
                + "action config for '" + ancestor + "' to extend.");
        }

        // Was our actionConfig's class overridden already?
        if (actionConfig.getClass().equals(ActionMapping.class)) {
            // Ensure that our config is using the correct class
            if (!baseConfig.getClass().equals(actionConfig.getClass())) {
                // Replace the config with an instance of the correct class
                ActionConfig newActionConfig = null;
                String baseConfigClassName = baseConfig.getClass().getName();

                try {
                    newActionConfig =
                        (ActionConfig) RequestUtils.applicationInstance(baseConfigClassName);

                    // copy the values
                    BeanUtils.copyProperties(newActionConfig, actionConfig);

                    // copy the forward and exception configs, too
                    ForwardConfig[] forwards =
                        actionConfig.findForwardConfigs();

                    for (ForwardConfig forwardsConfig : forwards) {
                        newActionConfig.addForwardConfig(forwardsConfig);
                    }

                    ExceptionConfig[] exceptions =
                        actionConfig.findExceptionConfigs();

                    for (ExceptionConfig exceptionsConfig : exceptions) {
                        newActionConfig.addExceptionConfig(exceptionsConfig);
                    }
                } catch (Exception e) {
                    handleCreationException(baseConfigClassName, e);
                }

                // replace actionConfig with newActionConfig
                moduleConfig.removeActionConfig(actionConfig);
                moduleConfig.addActionConfig(newActionConfig);
                actionConfig = newActionConfig;
            }
        }

        return actionConfig;
    }

    /**
     * General handling for exceptions caught while inheriting config
     * information.
     */
    private void handleGeneralExtensionException(String configType,
        String configName, Exception e) throws ServletException {
        String errorMessage =
            internal.getMessage("configExtends", configType, configName);

        log.error(errorMessage, e);
        UnavailableException e2 = new UnavailableException(errorMessage);
        e2.initCause(e);
        throw e2;
    }

    /**
     * Handle errors caused by configuration classes that could not be
     * created during extension processing.
     */
    private void handleCreationException(String className, Exception e)
        throws ServletException {
        String errorMessage =
            internal.getMessage("configExtends.creation", className);

        log.error(errorMessage, e);
        UnavailableException e2 = new UnavailableException(errorMessage);
        e2.initCause(e);
        throw e2;
    }

    /**
     * Initialize the message resources for the module: create a
     * <code>MessageResources</code> for each <code>message-resources</code>
     * element and store it in the servlet context under its key, suffixed
     * with the module prefix (classic per-module storage).
     */
    protected void initModuleMessageResources(ModuleConfig mconfig)
        throws ServletException {
        String prefix = mconfig.getPrefix();
        for (MessageResourcesConfig mrc : mconfig
            .findMessageResourcesConfigs()) {
            try {
                MessageResourcesFactory factoryObject =
                    (MessageResourcesFactory) RequestUtils
                        .applicationInstance(mrc.getFactory(),
                            Thread.currentThread().getContextClassLoader());
                factoryObject.setConfig(mrc);
                factoryObject.setReturnNull(mrc.getNull());
                MessageResources resources =
                    factoryObject.createResources(mrc.getParameter());
                resources.setReturnNull(mrc.getNull());
                if (resources instanceof PropertyMessageResources property) {
                    MessageSource source = applicationMessageSource();
                    if (source != null) {
                        property.setMessageSource(source);
                    }
                }
                getServletContext().setAttribute(mrc.getKey() + prefix,
                    resources);
                if (prefix.isEmpty()) {
                    getServletContext().setAttribute(mrc.getKey(), resources);
                }
            } catch (Exception e) {
                throw new ServletException(
                    "Cannot initialize MessageResources of key "
                        + mrc.getKey() + " (parameter "
                        + mrc.getParameter() + ")", e);
            }
        }
    }

    /**
     * Return the application's Spring MessageSource when it is safe to use
     * as the backing source of the classic bundle. The Struts bridge itself
     * is never injected back (that would recurse); in Boot coexistence mode
     * the bridge owns the application source chain, so the bundle keeps its
     * own source.
     */
    protected MessageSource applicationMessageSource() {
        if (applicationContext == null) {
            return null;
        }
        try {
            MessageSource source = applicationContext.getBean(
                "messageSource", MessageSource.class);
            if (source instanceof StrutsMessageSource
                || source instanceof org.apache.struts.spring
                    .MessageResourcesMessageSource
                || applicationContext.containsBean("strutsMessageSource")) {
                return null;
            }
            return source;
        } catch (org.springframework.beans.BeansException e) {
            return null;
        }
    }

    /**
     * Initialize the plugins for the module in registration order. A plugin
     * class registered as a Spring bean is resolved from the context (with
     * dependency injection); otherwise it is created directly. Declared
     * <code>set-property</code> values are applied to the instance.
     */
    protected void initModulePlugIns(ModuleConfig mconfig)
        throws ServletException {
        List<PlugIn> modulePlugInList = new ArrayList<>();
        modulePlugInsByPrefix.put(mconfig.getPrefix(), modulePlugInList);
        getServletContext().setAttribute(
            Globals.PLUG_INS_KEY + mconfig.getPrefix(), modulePlugInList);
        for (PlugInConfig plugInConfig : mconfig.findPlugInConfigs()) {
            String className = plugInConfig.getClassName();
            try {
                PlugIn plugin = resolvePlugIn(className);
                applyPluginProperties(plugin, plugInConfig);
                plugInConfig.freeze();
                // Pass the current plugIn config object to the PlugIn.
                // The property is set only if the plugin declares it
                // (classic contract, needed by TilesPlugin).
                try {
                    org.apache.commons.beanutils.PropertyUtils.setProperty(
                        plugin, "currentPlugInConfigObject", plugInConfig);
                } catch (Exception e) {
                    // fail silently like the classic ActionServlet
                }
                plugin.init(this, mconfig);
                modulePlugInList.add(plugin);
                plugIns.add(plugin);
            } catch (Exception e) {
                throw new ServletException(
                    "Cannot initialize plugin " + className, e);
            }
        }
    }

    /**
     * Resolve a plugin instance: from the Spring context if a bean of that
     * class is registered, otherwise by direct creation.
     */
    protected PlugIn resolvePlugIn(String className) throws Exception {
        if (applicationContext != null) {
            for (String beanName : applicationContext
                .getBeanNamesForType(PlugIn.class)) {
                Class<?> beanClass = applicationContext.getType(beanName);
                if (beanClass != null
                    && className.equals(beanClass.getName())) {
                    return applicationContext.getBean(beanName, PlugIn.class);
                }
            }
        }
        return (PlugIn) RequestUtils.applicationInstance(className,
            Thread.currentThread().getContextClassLoader());
    }

    private void applyPluginProperties(PlugIn plugin,
        PlugInConfig plugInConfig) throws Exception {
        Map<String, Object> properties = plugInConfig.getProperties();
        if (properties.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> entry : properties.entrySet()) {
            BeanUtils.setProperty(plugin, entry.getKey(), entry.getValue());
        }
    }

    /**
     * Process an HTTP request through the module's request processor. This
     * is the classic web.xml entry point; Boot mode routes through the
     * Spring MVC handler adapter instead.
     */
    protected void process(HttpServletRequest request,
        HttpServletResponse response) throws IOException, ServletException {
        ModuleUtils.getInstance().selectModule(request, getServletContext());
        ModuleConfig config = ModuleUtils.getInstance()
            .getModuleConfig(request);
        if (config == null) {
            config = getModuleConfig();
        }
        ActionMapping mapping = findActionMapping(request, config);
        if (mapping == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            getRequestProcessor(config).process(request, response, mapping);
        } catch (IOException | ServletException e) {
            throw e;
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    /**
     * Resolve the action mapping for the current request using the classic
     * servlet mapping and the module prefix.
     */
    protected ActionMapping findActionMapping(HttpServletRequest request,
        ModuleConfig config) throws ServletException {
        String path = request.getServletPath();
        if (request.getPathInfo() != null) {
            path = ((path == null) ? "" : path) + request.getPathInfo();
        }
        List<String> mappings = servletMappings.isEmpty()
            ? List.of(servletMapping) : servletMappings;
        for (String mapping : mappings) {
            String actionPath = stripServletMapping(path, mapping);
            if (actionPath == null) {
                continue;
            }
            String prefix = config.getPrefix();
            if (prefix != null && prefix.length() > 1
                && actionPath.startsWith(prefix)) {
                actionPath = actionPath.substring(prefix.length());
            }
            ActionConfig action = config.findActionConfig(actionPath);
            if (action != null) {
                if (!(action instanceof ActionMapping actionMapping)) {
                    throw new ServletException("ActionConfig of path "
                        + actionPath + " is not an ActionMapping");
                }
                return actionMapping;
            }
        }
        ActionConfig unknown = ModuleUtils.findUnknownAction(config);
        if (unknown == null) {
            return null;
        }
        if (!(unknown instanceof ActionMapping mapping)) {
            throw new ServletException("Unknown ActionConfig is not an "
                + "ActionMapping");
        }
        return mapping;
    }

    private String stripServletMapping(String path, String mapping) {
        if (path == null || mapping == null) {
            return null;
        }
        if (mapping.startsWith("*.")) {
            String suffix = mapping.substring(1);
            return path.endsWith(suffix)
                ? path.substring(0, path.length() - suffix.length()) : null;
        }
        if (mapping.endsWith("/*")) {
            String prefix = mapping.substring(0, mapping.length() - 2);
            return path.startsWith(prefix)
                ? path.substring(prefix.length()) : null;
        }
        return path.equals(mapping) ? "" : null;
    }

    @Override
    public void doGet(HttpServletRequest request,
        HttpServletResponse response) throws IOException, ServletException {
        process(request, response);
    }

    @Override
    public void doPost(HttpServletRequest request,
        HttpServletResponse response) throws IOException, ServletException {
        process(request, response);
    }

    /**
     * Return the processor serving the given module, creating and caching it
     * on first use.
     */
    public org.apache.struts.action.RequestProcessor getRequestProcessor(
        ModuleConfig config) throws ServletException {
        try {
            org.apache.struts.spring.RequestProcessor processor =
                requestProcessorRegistry().getProcessor(config);
            if (processor instanceof org.apache.struts.action.RequestProcessor
                    classic) {
                return classic;
            }
            throw new ServletException("Request processor "
                + processor.getClass().getName() + " for module "
                + config.getPrefix()
                + " is not a classic RequestProcessor");
        } catch (ServletException e) {
            throw e;
        } catch (Exception e) {
            throw new ServletException(
                "Cannot initialize request processor for module "
                    + config.getPrefix(), e);
        }
    }

    private RequestProcessorRegistry requestProcessorRegistry() {
        if (requestProcessorRegistry == null) {
            StrutsInstanceResolver resolver = instanceResolver;
            if (resolver == null) {
                resolver = new StrutsInstanceResolver();
                ApplicationContext context = applicationContext;
                if (context == null) {
                    try {
                        context = WebApplicationContextUtils
                            .getWebApplicationContext(getServletContext());
                    } catch (IllegalStateException e) {
                        context = null;
                    }
                }
                if (context != null) {
                    resolver.setApplicationContext(context);
                }
            }
            requestProcessorRegistry = new RequestProcessorRegistry(null,
                this, resolver);
            requestProcessorRegistry.setServletContext(getServletContext());
        }
        return requestProcessorRegistry;
    }

    /**
     * Return the default module configuration.
     */
    public ModuleConfig getModuleConfig() {
        return defaultModule();
    }

    /**
     * Return the module configuration for the given prefix (the default
     * module has prefix "").
     */
    public ModuleConfig getModuleConfig(String prefix) {
        return moduleConfigs.get(prefix);
    }

    private ModuleConfig defaultModule() {
        ModuleConfig mconfig = moduleConfigs.get("");
        if (mconfig == null) {
            throw new IllegalStateException(
                "Module configuration is not initialized yet");
        }
        return mconfig;
    }
}
