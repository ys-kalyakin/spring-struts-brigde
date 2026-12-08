package org.apache.struts.action;

/**
 * A class that encapsulates the error messages being reported by the
 * <code>validate()</code> and <code>validate()</code> methods of an
 * <code>ActionForm</code>.
 *
 * <p>Ported from weblegacy/struts1 1.5.x (org.apache.struts.action.ActionErrors).</p>
 */
public class ActionErrors extends ActionMessages {

    private static final long serialVersionUID = -962678529916763747L;

    public ActionErrors() {
        super();
    }

    /**
     * Create a copy initialized with the given errors.
     */
    public ActionErrors(ActionErrors messages) {
        super(messages);
    }
}
