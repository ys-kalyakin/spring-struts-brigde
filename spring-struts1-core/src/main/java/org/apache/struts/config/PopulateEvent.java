package org.apache.struts.config;

/**
 * Constants for the reset and population events of action forms.
 *
 * @since Struts 1.4
 */
public abstract class PopulateEvent {

    /** Population/reset always occurs. */
    public static final String ALL = "all";

    /** Population/reset occurs when the form is cancelled. */
    public static final String CANCEL = "cancel";

    /** Population/reset occurs when the action was reached by a chain. */
    public static final String CHAIN = "chain";

    /** Population/reset occurs for a forwarded request. */
    public static final String FORWARD = "forward";

    /** Population/reset occurs for an included request. */
    public static final String INCLUDE = "include";

    /** Population/reset never occurs. */
    public static final String NONE = "none";

    /** Population/reset occurs for an ordinary client request. */
    public static final String REQUEST = "request";

    protected PopulateEvent() {
    }
}
