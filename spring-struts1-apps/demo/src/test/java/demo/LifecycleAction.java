package demo;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.action.Action;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

/**
 * Test-only action used by the lifecycle integration test.
 */
public class LifecycleAction extends Action {

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
        HttpServletRequest request, HttpServletResponse response)
        throws Exception {
        response.setContentType("text/plain");
        String mode = mapping.getParameter();
        if ("instance".equals(mode)) {
            response.getWriter().write(
                "instance=" + System.identityHashCode(this));
        } else if ("unknown".equals(mode)) {
            response.getWriter().write("unknown");
        } else if ("admin".equals(mode)) {
            response.getWriter().write("admin");
        } else if ("cancel".equals(mode)) {
            response.getWriter().write("cancel");
        } else if ("populate".equals(mode)) {
            String name = (form == null) ? null
                : ((LifecycleForm) form).getName();
            response.getWriter().write("name=" + name);
        }
        return null;
    }
}
