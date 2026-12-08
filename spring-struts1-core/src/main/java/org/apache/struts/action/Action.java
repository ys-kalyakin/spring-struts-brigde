package org.apache.struts.action;

import java.util.Locale;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.apache.struts.Globals;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.util.MessageResources;
import org.apache.struts.util.ModuleUtils;

/**
 * An <strong>Action</strong> is an adapter between the contents of an
 * incoming HTTP request and the corresponding business logic that should be
 * executed to process this request.
 *
 * <p>Ported from weblegacy/struts1 1.5.x (org.apache.struts.action.Action).</p>
 */
public class Action implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * The "success" forward name (classic public constant).
     */
    public static final String SUCCESS = "success";

    /**
     * The "continue" forward name (classic public constant).
     */
    public static final String CONTINUE = "continue";

    /**
     * The "input" forward name (classic public constant).
     */
    public static final String INPUT = "input";

    /**
     * The "login" forward name (classic public constant).
     */
    public static final String LOGIN = "login";

    /**
     * The "error" forward name (classic public constant).
     */
    public static final String ERROR = "error";

    /**
     * The "severe" forward name for severe errors (classic public
     * constant).
     */
    public static final String SEVERE_ERROR = "severe";

    /** The processor for transactional tokens (classic protected field). */
    private static org.apache.struts.util.TokenProcessor token =
        org.apache.struts.util.TokenProcessor.getInstance();

    /**
     * The <code>ActionServlet</code> that owns this class.
     */
    protected transient ActionServlet servlet = null;

    /**
     * Return <code>true</code> if there is a transaction token stored in
     * the user's current session, and the value submitted as a request
     * parameter matches it (classic transactional token API).
     */
    protected boolean isTokenValid(HttpServletRequest request) {
        return token.isTokenValid(request, false);
    }

    /**
     * As {@link #isTokenValid(HttpServletRequest)}, optionally resetting
     * the saved token after the check.
     */
    protected boolean isTokenValid(HttpServletRequest request, boolean reset) {
        return token.isTokenValid(request, reset);
    }

    /**
     * Reset the saved transaction token in the user's session.
     */
    protected void resetToken(HttpServletRequest request) {
        token.resetToken(request);
    }

    /**
     * Save a new transaction token in the user's current session, creating
     * a new session if necessary.
     */
    protected void saveToken(HttpServletRequest request) {
        token.saveToken(request);
    }

    /**
     * Return the ActionServlet instance that owns this Action.
     */
    public ActionServlet getServlet() {
        return servlet;
    }

    /**
     * Set the ActionServlet instance that owns this Action.
     */
    public void setServlet(ActionServlet servlet) {
        this.servlet = servlet;
    }

    /**
     * Process the specified non-HTTP request, and create the corresponding
     * non-HTTP response. The default implementation delegates to the HTTP
     * overload and returns <code>null</code> for non-HTTP requests.
     */
    public ActionForward execute(ActionMapping mapping, ActionForm form,
        ServletRequest request, ServletResponse response) throws Exception {
        try {
            return execute(mapping, form, (HttpServletRequest) request,
                (HttpServletResponse) response);
        } catch (ClassCastException e) {
            return null;
        }
    }

    /**
     * Process the specified HTTP request, and create the corresponding HTTP
     * response, returning an <code>ActionForward</code> object describing
     * where and how control should be forwarded, or <code>null</code> if the
     * response has already been completed. Subclasses override this method.
     */
    public ActionForward execute(ActionMapping mapping, ActionForm form,
        HttpServletRequest request, HttpServletResponse response)
        throws Exception {
        return null;
    }

    /**
     * Add the specified errors to any errors already stored in the request.
     */
    protected void addErrors(HttpServletRequest request,
        ActionMessages errors) {
        if (errors == null) {
            return;
        }
        ActionMessages requestErrors =
            (ActionMessages) request.getAttribute(Globals.ERROR_KEY);
        if (requestErrors == null) {
            requestErrors = new ActionMessages();
        }
        requestErrors.add(errors);
        if (requestErrors.isEmpty()) {
            request.removeAttribute(Globals.ERROR_KEY);
        } else {
            request.setAttribute(Globals.ERROR_KEY, requestErrors);
        }
    }

    /**
     * Add the specified messages to any messages already stored in the
     * request.
     */
    protected void addMessages(HttpServletRequest request,
        ActionMessages messages) {
        if (messages == null) {
            return;
        }
        ActionMessages requestMessages =
            (ActionMessages) request.getAttribute(Globals.MESSAGE_KEY);
        if (requestMessages == null) {
            requestMessages = new ActionMessages();
        }
        requestMessages.add(messages);
        if (requestMessages.isEmpty()) {
            request.removeAttribute(Globals.MESSAGE_KEY);
        } else {
            request.setAttribute(Globals.MESSAGE_KEY, requestMessages);
        }
    }

    /**
     * Generate a new transaction token and save it in the user's session.
     */
    protected String generateToken(HttpServletRequest request) {
        return token.generateToken(request);
    }

    /**
     * Return the errors already stored in the request, or a new empty
     * collection.
     */
    protected ActionMessages getErrors(HttpServletRequest request) {
        ActionMessages errors =
            (ActionMessages) request.getAttribute(Globals.ERROR_KEY);
        return (errors == null) ? new ActionMessages() : errors;
    }

    /**
     * Return the messages already stored in the request, or a new empty
     * collection.
     */
    protected ActionMessages getMessages(HttpServletRequest request) {
        ActionMessages messages =
            (ActionMessages) request.getAttribute(Globals.MESSAGE_KEY);
        return (messages == null) ? new ActionMessages() : messages;
    }

    /**
     * Save the specified error messages keys into the appropriate request
     * attribute for use by the &lt;html:errors&gt; tag, if any messages are
     * required. Otherwise, ensure that the request attribute is not created.
     */
    protected void saveErrors(HttpServletRequest request,
        ActionMessages errors) {
        if (errors == null || errors.isEmpty()) {
            request.removeAttribute(Globals.ERROR_KEY);
            return;
        }
        request.setAttribute(Globals.ERROR_KEY, errors);
    }

    /**
     * Save the specified error messages keys into the appropriate session
     * attribute for use by the &lt;html:errors&gt; tag, if any messages are
     * required. Otherwise, ensure that the session attribute is not created.
     */
    protected void saveErrors(HttpSession session, ActionMessages errors) {
        if (errors == null || errors.isEmpty()) {
            session.removeAttribute(Globals.ERROR_KEY);
            return;
        }
        session.setAttribute(Globals.ERROR_KEY, errors);
    }

    /**
     * Save the specified messages keys into the appropriate request attribute
     * for use by the &lt;html:messages&gt; tag, if any messages are required.
     * Otherwise, ensure that the request attribute is not created.
     */
    protected void saveMessages(HttpServletRequest request,
        ActionMessages messages) {
        if (messages == null || messages.isEmpty()) {
            request.removeAttribute(Globals.MESSAGE_KEY);
            return;
        }
        request.setAttribute(Globals.MESSAGE_KEY, messages);
    }

    /**
     * Save the specified messages keys into the appropriate session
     * attribute for use by the html:messages tag. Null or empty messages
     * remove any existing session attribute.
     */
    protected void saveMessages(HttpSession session, ActionMessages messages) {
        if (messages == null || messages.isEmpty()) {
            session.removeAttribute(Globals.MESSAGE_KEY);
            return;
        }
        session.setAttribute(Globals.MESSAGE_KEY, messages);
    }

    /**
     * Return the user's currently selected <code>Locale</code>, preferring
     * the session attribute named by {@link Globals#LOCALE_KEY} and falling
     * back to the request locale.
     */
    protected java.util.Locale getLocale(HttpServletRequest request) {
        return org.apache.struts.util.RequestUtils.getUserLocale(request,
            null);
    }

    /**
     * Set the user's currently selected locale in the session.
     */
    protected void setLocale(HttpServletRequest request, Locale locale) {
        HttpSession session = request.getSession();
        if (locale == null) {
            locale = Locale.getDefault();
        }
        session.setAttribute(Globals.LOCALE_KEY, locale);
    }

    /**
     * Return the default <code>MessageResources</code> instance of the
     * current module.
     */
    protected MessageResources getResources(HttpServletRequest request) {
        return (MessageResources) request.getAttribute(Globals.MESSAGES_KEY);
    }

    /**
     * Return the specified message resources instance of the current module,
     * selected by the bundle key of its <code>message-resources</code>
     * element.
     */
    protected MessageResources getResources(HttpServletRequest request,
        String key) {
        ServletContext context = getServlet().getServletContext();
        ModuleConfig moduleConfig =
            ModuleUtils.getInstance().getModuleConfig(request, context);
        return (MessageResources) context.getAttribute(key
            + moduleConfig.getPrefix());
    }

    /**
     * Return <code>true</code> if the current form's cancel button was
     * pressed: the request attribute named by {@link Globals#CANCEL_KEY} has
     * been set (normally by the <code>html:cancel</code> tag).
     */
    protected boolean isCancelled(HttpServletRequest request) {
        return (request.getAttribute(Globals.CANCEL_KEY) != null);
    }
}
