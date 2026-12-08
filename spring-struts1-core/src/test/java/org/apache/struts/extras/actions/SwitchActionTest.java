package org.apache.struts.extras.actions;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

import org.apache.struts.Globals;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reference behavior of {@link SwitchAction}.
 */
class SwitchActionTest {

    @Test
    void validPrefixSelectsTheModuleAndForwardsToPage() throws Exception {
        MockServletContext context = new MockServletContext();
        ModuleConfig admin = ModuleConfigFactory.createFactory()
            .createModuleConfig("/admin");
        context.setAttribute(Globals.MODULE_KEY + "/admin", admin);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("prefix", "/admin");
        request.setParameter("page", "/report.do");

        SwitchAction action = new SwitchAction();
        action.setServlet(new StubServlet(context));

        ActionForward forward = action.execute(new ActionMapping(), null,
            request, new MockHttpServletResponse());

        assertEquals("/report.do", forward.getPath());
        assertSame(admin, request.getAttribute(Globals.MODULE_KEY));
    }

    @Test
    void missingParametersFail() {
        SwitchAction action = new SwitchAction();

        ServletException exception = assertThrows(ServletException.class,
            () -> action.execute(new ActionMapping(), null,
                new MockHttpServletRequest(), new MockHttpServletResponse()));
        assertTrue(exception.getMessage()
            .contains("Switch requires both 'prefix' and 'page'"),
            exception.getMessage());
    }

    @Test
    void unknownPrefixFails() {
        MockServletContext context = new MockServletContext();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("prefix", "/missing");
        request.setParameter("page", "/report.do");

        SwitchAction action = new SwitchAction();
        action.setServlet(new StubServlet(context));

        ServletException exception = assertThrows(ServletException.class,
            () -> action.execute(new ActionMapping(), null, request,
                new MockHttpServletResponse()));
        assertTrue(exception.getMessage()
            .contains("Invalid module prefix '/missing'"),
            exception.getMessage());
    }

    /** Supplies the servlet context without booting the full servlet. */
    static class StubServlet extends ActionServlet {

        private static final long serialVersionUID = 1L;

        private final transient ServletContext context;

        StubServlet(ServletContext context) {
            this.context = context;
        }

        @Override
        public ServletContext getServletContext() {
            return context;
        }
    }
}
