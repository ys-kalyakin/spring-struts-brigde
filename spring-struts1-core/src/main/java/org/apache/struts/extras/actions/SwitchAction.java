package org.apache.struts.extras.actions;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.struts.Globals;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.util.ModuleUtils;

/**
 * Switches to the module named by the <code>prefix</code> request parameter
 * and forwards to the module-relative <code>page</code> parameter.
 *
 * <p>Ported from weblegacy/struts1 1.5.x
 * (org.apache.struts.extras.actions.SwitchAction).</p>
 */
public class SwitchAction extends BaseAction {

    private static final long serialVersionUID = -8632296010034881915L;

    private static final Logger log =
        LoggerFactory.getLogger(SwitchAction.class);

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
        HttpServletRequest request, HttpServletResponse response)
        throws Exception {
        String page = request.getParameter("page");
        String prefix = request.getParameter("prefix");

        if ((page == null) || (prefix == null)) {
            String message = messages.getMessage("switch.required");

            log.error(message);
            throw new ServletException(message);
        }

        ModuleUtils.getInstance().selectModule(prefix, request,
            getServlet().getServletContext());

        if (request.getAttribute(Globals.MODULE_KEY) == null) {
            String message = messages.getMessage("switch.prefix", prefix);

            log.error(message);
            throw new ServletException(message);
        }

        return new ActionForward(page);
    }
}
