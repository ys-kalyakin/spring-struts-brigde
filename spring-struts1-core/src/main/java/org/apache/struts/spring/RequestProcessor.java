package org.apache.struts.spring;

import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.context.ApplicationContext;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.context.ServletContextAware;

import org.apache.struts.Globals;
import org.apache.struts.action.Action;
import org.apache.struts.action.ActionErrors;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionMessages;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.action.ExceptionHandler;
import org.apache.struts.action.InvalidCancelException;
import org.apache.struts.config.ExceptionConfig;
import org.apache.struts.config.FormBeanConfig;
import org.apache.struts.config.ForwardConfig;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.PopulateEvent;
import org.apache.struts.util.ModuleUtils;
import org.apache.struts.util.RequestUtils;
import org.apache.struts.util.SessionFormMutexRegistry;
import org.apache.struts.upload.MultipartRequestWrapper;

import org.springframework.web.multipart.MultipartHttpServletRequest;

/**
 * The engine's request processor: an analog of the classic Struts 1
 * <code>RequestProcessor</code> with the same lifecycle stages exposed as
 * protected hooks. A module may name a subclass in its controller
 * configuration; the engine creates one instance per module, injects its
 * Spring dependencies and initializes it before the first request.
 *
 * <p>{@link #process} is final and orchestrates the pipeline:
 * preprocess, multipart, content, no-cache, locale, form creation, populate,
 * validation, action execution, forward processing and exception handling.
 * Subclasses override the stage hooks, not the orchestration. Hooks run
 * concurrently for requests of the same module, so implementations must be
 * stateless or thread-safe; the engine never mutates processor state after
 * {@link #init}.</p>
 */
public class RequestProcessor implements ServletContextAware {

    private static final Logger log =
        LoggerFactory.getLogger(RequestProcessor.class);

    /** The compatibility facade, also the source of the application context. */
    protected ActionServlet actionServlet;

    /** Resolves action and form instances through Spring. */
    protected StrutsInstanceResolver instanceResolver;

    protected ServletContext servletContext;

    /** The module this processor instance serves (set by {@link #init}). */
    protected ModuleConfig moduleConfig;

    /**
     * The definition-forward resolvers resolved from the application
     * context once on first use; an empty list is cached too (bean
     * definitions registered later are not picked up).
     */
    private volatile List<DefinitionForwardResolver> definitionResolvers;

    /**
     * Constructor used by the built-in adapter. Custom processors are
     * created by Spring and receive their collaborators through
     * {@link #init}.
     */
    protected RequestProcessor(ActionServlet actionServlet,
        StrutsInstanceResolver instanceResolver) {
        this.actionServlet = actionServlet;
        this.instanceResolver = instanceResolver;
    }

    /**
     * Public no-argument constructor for custom processor classes created
     * by Spring.
     */
    public RequestProcessor() {
    }

    /**
     * Initialize this processor for one module. Called once before the first
     * request; subclasses overriding it must call <code>super.init</code>.
     */
    public void init(ActionServlet actionServlet, ModuleConfig moduleConfig,
        ServletContext servletContext,
        StrutsInstanceResolver instanceResolver) {
        this.actionServlet = actionServlet;
        this.moduleConfig = moduleConfig;
        this.servletContext = servletContext;
        this.instanceResolver = instanceResolver;
        this.definitionResolvers = null;
    }

    /**
     * Release resources at application shutdown. Called once for each custom
     * processor the engine created.
     */
    public void destroy() {
        // No resources by default.
    }

    @Override
    public void setServletContext(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    /**
     * Run the complete request lifecycle for the given action mapping.
     */
    public final void process(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping) throws Exception {
        ModuleConfig config = resolveModuleConfig(request, mapping);
        request.setAttribute(Globals.MAPPING_KEY, mapping);
        request.setAttribute(Globals.MODULE_KEY, config);

        ActionForm form = null;
        try {
            if (!processPreprocess(request, response)) {
                return;
            }

            processCachedMessages(request, response);
            request = processMultipart(request);
            // Classic postback support: html:form without an action submits
            // to the URI of the current action.
            if (request.getAttribute(Globals.ORIGINAL_URI_KEY) == null) {
                request.setAttribute(Globals.ORIGINAL_URI_KEY,
                    request.getServletPath());
            }

            processContent(response, config);
            processNoCache(response, config);
            processLocale(request, config);

            if (!processRoles(request, response, mapping)) {
                return;
            }

            form = processActionForm(request, mapping, config);
            processPopulate(request, mapping, form);

            if (processValidate(request, response, mapping, form)) {
                return;
            }

            if (processForward(request, response, mapping)) {
                return;
            }
            if (processInclude(request, response, mapping)) {
                return;
            }

            Action action = processActionCreate(request, response, mapping);
            ActionForward forward = processActionPerform(request, response,
                action, form, mapping);
            processForwardConfig(request, response, forward);
        } catch (Exception e) {
            processException(request, response, e, mapping, form);
        } finally {
            // Multipart cleanup: temp files of the parsed request are
            // destroyed once the response has been fully produced (the
            // rollback() of the classic pipeline on validation failures is
            // kept too; both are idempotent).
            cleanupMultipart(form);
        }
    }

    /**
     * Resolve the module of the request: the handler mapping has already
     * selected it by path prefix; fall back to the mapping's own module
     * configuration, then to the default module.
     */
    protected ModuleConfig resolveModuleConfig(HttpServletRequest request,
        ActionMapping mapping) {
        ModuleConfig config = ModuleUtils.getInstance().getModuleConfig(request);
        if (config == null) {
            config = mapping.getModuleConfig();
        }
        if (config == null) {
            config = actionServlet.getModuleConfig();
        }
        return config;
    }

    /**
     * Preprocess the request before any other lifecycle stage.
     *
     * @return <code>false</code> when the response is complete and the rest
     *         of the pipeline must be skipped
     */
    protected boolean processPreprocess(HttpServletRequest request,
        HttpServletResponse response) throws Exception {
        return true;
    }

    /**
     * Check the roles declared by the action mapping. When the user has none
     * of them, send 403 and stop the pipeline.
     *
     * @return true when the request may continue
     */
    protected boolean processRoles(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping)
        throws Exception {
        String[] roles = mapping.getRoleNames();
        if (roles == null || roles.length == 0) {
            return true;
        }
        for (String role : roles) {
            if (request.isUserInRole(role)) {
                log.debug("User '{}' has role '{}', granting access",
                    request.getRemoteUser(), role);
                return true;
            }
        }
        log.debug("User '{}' has none of the roles required by {}",
            request.getRemoteUser(), mapping.getPath());
        String message = actionServlet.getInternal() != null
            ? actionServlet.getInternal().getMessage("notAuthorized",
                mapping.getPath())
            : "User is not authorized to access action " + mapping.getPath();
        // Set the status directly: sendError would dispatch to the container
        // error page, which a shared DispatcherServlet may not serve.
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("text/plain");
        response.getWriter().write(message);
        return false;
    }

    /**
     * Remove session-cached messages that a previous page has already
     * accessed, so they are rendered once.
     */
    protected void processCachedMessages(HttpServletRequest request,
        HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        removeAccessedMessages(session, Globals.MESSAGE_KEY);
        removeAccessedMessages(session, Globals.ERROR_KEY);
    }

    private void removeAccessedMessages(HttpSession session, String key) {
        Object value = session.getAttribute(key);
        if (value instanceof ActionMessages messages && messages.isAccessed()) {
            session.removeAttribute(key);
        }
    }

    /**
     * Wrap a multipart POST request into a <code>MultipartRequestWrapper</code>
     * so that text elements parsed from the body become visible as request
     * parameters; non-multipart requests are returned unchanged.
     *
     * <p>Ported from the classic <code>RequestProcessor.processMultipart</code>.</p>
     */
    protected HttpServletRequest processMultipart(HttpServletRequest request) {
        if (request instanceof MultipartHttpServletRequest) {
            // already resolved by a user-configured Spring MultipartResolver
            return request;
        }
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return request;
        }

        String contentType = request.getContentType();

        if ((contentType != null)
            && contentType.startsWith("multipart/form-data")) {
            return new MultipartRequestWrapper(request);
        }
        return request;
    }

    /**
     * Destroy the temporary resources of the form's multipart handler, if
     * any (classic <code>MultipartRequestHandler.finish()</code>).
     */
    protected void cleanupMultipart(ActionForm form) {
        if (form != null && form.getMultipartRequestHandler() != null) {
            form.getMultipartRequestHandler().finish();
        }
    }

    /**
     * Set the content type configured for this application on the response.
     */
    protected void processContent(HttpServletResponse response,
        ModuleConfig moduleConfig) {
        String contentType = moduleConfig.getControllerConfig()
            .getContentType();
        if (contentType != null) {
            response.setContentType(contentType);
        }
    }

    /**
     * Set the no-cache HTTP headers if configured for this application.
     */
    protected void processNoCache(HttpServletResponse response,
        ModuleConfig moduleConfig) {
        if (moduleConfig.getControllerConfig().getNocache()) {
            response.setHeader("Pragma", "No-cache");
            response.setHeader("Cache-Control", "no-cache,no-store,max-age=0");
            response.setDateHeader("Expires", 1);
        }
    }

    /**
     * Select and store the Locale for this request into the user's session
     * if not already present, when the application is configured to do so
     * (the classic <code>locale</code> controller setting, on by default).
     */
    protected void processLocale(HttpServletRequest request,
        ModuleConfig moduleConfig) {
        if (!moduleConfig.getControllerConfig().getLocale()) {
            return;
        }
        HttpSession session = request.getSession();
        Locale locale = (Locale) session.getAttribute(Globals.LOCALE_KEY);
        if (locale == null && request.getLocale() != null) {
            locale = request.getLocale();
            session.setAttribute(Globals.LOCALE_KEY, locale);
        }
        if (locale != null) {
            // Make spring:message and other RequestContext users follow the
            // locale selected through Struts. DispatcherServlet restores the
            // previous context after the request.
            LocaleContextHolder.setLocale(locale);
        }
    }

    /**
     * Create (or reuse, for session scope) the form bean associated with
     * this mapping and store it under the configured scope.
     */
    protected ActionForm processActionForm(HttpServletRequest request,
        ActionMapping mapping, ModuleConfig moduleConfig) throws Exception {
        if (mapping.getName() == null) {
            return null;
        }
        FormBeanConfig config = moduleConfig
            .findFormBeanConfig(mapping.getName());
        if (config == null) {
            throw new ServletException("No form bean found under name "
                + mapping.getName() + " for path " + mapping.getPath());
        }
        String attribute = (mapping.getAttribute() != null)
            ? mapping.getAttribute()
            : mapping.getName();

        if ("request".equals(mapping.getScope())) {
            ActionForm instance = instanceResolver.resolveForm(config);
            request.setAttribute(attribute, instance);
            return instance;
        }
        // CVE-2016-1181: acquiring or creating the session instance is part
        // of the serialized form lifecycle window
        HttpSession session = request.getSession();
        synchronized (SessionFormMutexRegistry.mutexFor(session)) {
            ActionForm instance = (ActionForm) session.getAttribute(attribute);
            if (instance == null || !config.canReuse(instance)) {
                instance = instanceResolver.resolveForm(config);
                session.setAttribute(attribute, instance);
            }
            return instance;
        }
    }

    /**
     * Create the action instance for the mapping. The default resolves the
     * action through Spring and attaches the compatibility servlet.
     */
    protected Action processActionCreate(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping)
        throws Exception {
        Action action = instanceResolver.resolveAction(mapping);
        action.setServlet(actionServlet);
        return action;
    }

    /**
     * Process a mapping-level forward.
     *
     * @return true when the mapping declared a forward and it was processed
     */
    protected boolean processForward(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping)
        throws Exception {
        if (mapping.getForward() == null) {
            return false;
        }
        processForwardConfig(request, response,
            new ActionForward(mapping.getForward()));
        return true;
    }

    /**
     * Process a mapping-level include.
     *
     * @return true when the mapping declared an include and it was processed
     */
    protected boolean processInclude(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping)
        throws Exception {
        if (mapping.getInclude() == null) {
            return false;
        }
        doInclude(mapping.getInclude(), request, response);
        return true;
    }

    /**
     * Populate the properties of the specified form bean from the request
     * parameters, after resetting them. Multipart requests are parsed by the
     * configured <code>MultipartRequestHandler</code> before population.
     */
    protected void processPopulate(HttpServletRequest request,
        ActionMapping mapping, ActionForm form) throws Exception {
        if (form == null) {
            return;
        }

        form.setServlet(actionServlet);

        // The cancel flag drives the cancel selector and validation.
        if ((request.getParameter(Globals.CANCEL_PROPERTY) != null)
            || (request.getParameter(Globals.CANCEL_PROPERTY_X) != null)) {
            request.setAttribute(Globals.CANCEL_KEY, Boolean.TRUE);
        }

        if (mapping.getMultipartClass() != null) {
            request.setAttribute(Globals.MULTIPART_KEY,
                mapping.getMultipartClass());
        }

        boolean reset = shouldReset(request, mapping);
        boolean populate = shouldPopulate(request, mapping);
        if ("request".equals(mapping.getScope())) {
            if (reset) {
                form.reset(mapping, request);
            }
            if (populate) {
                RequestUtils.populate(form, mapping.getPrefix(),
                    mapping.getSuffix(), request);
            }
        } else {
            // CVE-2016-1181: reset and populate (including the multipart
            // parse and handler attachment) run under the session mutex, so
            // a concurrent request of the same session cannot interleave
            // them on the shared instance
            synchronized (SessionFormMutexRegistry.mutexFor(
                request.getSession())) {
                if (reset) {
                    form.reset(mapping, request);
                }
                if (populate) {
                    RequestUtils.populate(form, mapping.getPrefix(),
                        mapping.getSuffix(), request);
                }
            }
        }
    }

    /**
     * Return whether the mapping's reset selectors include the current
     * request state.
     */
    protected boolean shouldReset(HttpServletRequest request,
        ActionMapping mapping) {
        return shouldProcess(request, mapping.getResetNames());
    }

    /**
     * Return whether the mapping's populate selectors include the current
     * request state.
     */
    protected boolean shouldPopulate(HttpServletRequest request,
        ActionMapping mapping) {
        return shouldProcess(request, mapping.getPopulateNames());
    }

    /**
     * Apply the reference all/none/request/forward/include/chain/cancel
     * selector rules.
     */
    protected boolean shouldProcess(HttpServletRequest request,
        String[] events) {
        if (events == null || events.length == 0) {
            return true;
        }
        if (events.length == 1) {
            if (PopulateEvent.ALL.equals(events[0])) {
                return true;
            }
            if (PopulateEvent.NONE.equals(events[0])) {
                return false;
            }
        }
        boolean forwarded = RequestUtils.isRequestForwarded(request);
        boolean included = RequestUtils.isRequestIncluded(request);
        for (String event : events) {
            if (PopulateEvent.FORWARD.equals(event) && forwarded) {
                return true;
            }
            if (PopulateEvent.INCLUDE.equals(event) && included) {
                return true;
            }
            if (PopulateEvent.CHAIN.equals(event)
                && RequestUtils.isRequestChained(request)) {
                return true;
            }
            if (PopulateEvent.CANCEL.equals(event)
                && request.getAttribute(Globals.CANCEL_KEY) != null) {
                return true;
            }
            if (PopulateEvent.REQUEST.equals(event)
                && !forwarded && !included) {
                return true;
            }
        }
        return false;
    }

    /**
     * Call the <code>validate()</code> method of the form bean when the
     * mapping asks for validation. On errors, the errors are stored in the
     * request and control is forwarded to the input page; the caller must
     * stop processing then.
     *
     * @return <code>true</code> if the response has been handled (forward to
     *         the input page happened or an error was reported)
     */
    protected boolean processValidate(HttpServletRequest request,
        HttpServletResponse response, ActionMapping mapping, ActionForm form)
        throws Exception {
        if (!mapping.getValidate() || form == null) {
            return false;
        }
        if (request.getAttribute(Globals.CANCEL_KEY) != null) {
            if (mapping.getCancellable()) {
                log.debug("Cancelled transaction, skipping validation");
                return false;
            }
            request.removeAttribute(Globals.CANCEL_KEY);
            throw new InvalidCancelException();
        }
        ActionErrors errors = form.validate(mapping, request);
        if (errors == null || errors.isEmpty()) {
            return false;
        }

        // Special handling for multipart request
        if (form.getMultipartRequestHandler() != null) {
            form.getMultipartRequestHandler().rollback();
        }

        request.setAttribute(Globals.ERROR_KEY, errors);

        if (mapping.getInput() == null) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "Validation error, but no input attribute of path "
                    + mapping.getPath());
            return true;
        }
        processForwardConfig(request, response, mapping.getInputForward());
        return true;
    }

    /**
     * Invoke the action and return its forward. The engine has already
     * resolved the action bean and attached the servlet.
     */
    protected ActionForward processActionPerform(HttpServletRequest request,
        HttpServletResponse response, Action action, ActionForm form,
        ActionMapping mapping) throws Exception {
        return action.execute(mapping, form, request, response);
    }

    /**
     * Forward or redirect to the resource described by the forward
     * configuration, if any. Module-relative paths are expanded with the
     * module prefix (classic <code>processForwardConfig</code> semantics).
     * Before ordinary dispatch, registered
     * {@link DefinitionForwardResolver} beans get the chance to resolve the
     * path as a named view definition (the Spring-native tiles hook).
     */
    protected void processForwardConfig(HttpServletRequest request,
        HttpServletResponse response, ForwardConfig forward) throws Exception {
        if (forward == null) {
            return;
        }

        if (resolveDefinitionForward(forward.getPath(), request, response)) {
            return;
        }

        ModuleConfig config =
            ModuleUtils.getInstance().getModuleConfig(request);
        String forwardPath = forward.getPath();
        String uri;

        // Paths not starting with / are passed through without any
        // processing (they are already context-relative or absolute URLs)
        if (forwardPath.startsWith("/")) {
            uri = RequestUtils.forwardURL(request, forward, config);
        } else {
            uri = forwardPath;
        }

        if (forward.getRedirect()) {
            // Only prepend the context path for context-relative URIs
            if (uri.startsWith("/")) {
                uri = request.getContextPath() + uri;
            }
            response.sendRedirect(response.encodeRedirectURL(uri));
            return;
        }
        doForward(uri, request, response);
    }

    /**
     * Offer the raw forward path to the registered
     * {@link DefinitionForwardResolver} beans (if any). The resolver list
     * is resolved from the application context once (an empty list is
     * cached as well) instead of scanning bean definitions on every
     * forward.
     *
     * @return <code>true</code> if a resolver produced the response
     */
    protected boolean resolveDefinitionForward(String path,
        HttpServletRequest request, HttpServletResponse response)
        throws Exception {
        List<DefinitionForwardResolver> resolvers = this.definitionResolvers;
        if (resolvers == null) {
            ApplicationContext context = actionServlet
                .getApplicationContext();
            if (context == null) {
                return false;
            }
            resolvers = List.copyOf(context
                .getBeansOfType(DefinitionForwardResolver.class).values());
            this.definitionResolvers = resolvers;
        }
        for (DefinitionForwardResolver resolver : resolvers) {
            if (resolver.resolveForward(path, request, response)) {
                return true;
            }
        }
        return false;
    }

    protected void doForward(String path, HttpServletRequest request,
        HttpServletResponse response) throws Exception {
        RequestDispatcher dispatcher = servletContext
            .getRequestDispatcher(path);
        if (dispatcher == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                "Cannot get dispatcher for path " + path);
            return;
        }
        dispatcher.forward(request, response);
    }

    protected void doInclude(String path, HttpServletRequest request,
        HttpServletResponse response) throws Exception {
        RequestDispatcher dispatcher = servletContext
            .getRequestDispatcher(path);
        if (dispatcher == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                "Cannot get dispatcher for path " + path);
            return;
        }
        dispatcher.include(request, response);
    }

    /**
     * Handle the given exception: look up a matching
     * <code>ExceptionConfig</code> on the mapping (local first) or the
     * module (global) and delegate to its handler; rethrow into the
     * container when no configuration matches.
     */
    protected void processException(HttpServletRequest request,
        HttpServletResponse response, Exception exception,
        ActionMapping mapping, ActionForm form) throws Exception {
        ExceptionConfig config = (mapping != null)
            ? mapping.findException(exception.getClass())
            : null;
        if (config == null) {
            if (exception instanceof ServletException) {
                throw (ServletException) exception;
            }
            throw new ServletException(exception);
        }
        ExceptionHandler handler = (ExceptionHandler) RequestUtils
            .applicationInstance(config.getHandler(),
                Thread.currentThread().getContextClassLoader());
        ActionForward forward = handler.execute(exception, config, mapping,
            form, request, response);
        if (forward != null) {
            processForwardConfig(request, response, forward);
        }
    }
}
