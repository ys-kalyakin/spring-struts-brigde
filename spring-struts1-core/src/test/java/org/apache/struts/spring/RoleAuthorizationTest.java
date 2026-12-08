package org.apache.struts.spring;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.apache.struts.Globals;
import org.apache.struts.action.Action;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for role-based action authorization.
 */
class RoleAuthorizationTest {

    private final AtomicInteger executions = new AtomicInteger();

    private GenericApplicationContext context;

    private RequestProcessor processor;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.registerBean("countingAction", CountingAction.class,
            () -> new CountingAction(executions));
        context.refresh();

        StrutsInstanceResolver resolver = new StrutsInstanceResolver();
        resolver.setApplicationContext(context);
        processor = new RequestProcessor(new ActionServlet(), resolver);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    private ModuleConfig moduleWithRoles(String roles) {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        ActionMapping mapping = new ActionMapping();
        mapping.setPath("/secure");
        mapping.setType(CountingAction.class.getName());
        mapping.setRoles(roles);
        module.addActionConfig(mapping);
        return module;
    }

    private MockHttpServletRequest request(Set<String> userRoles) {
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public boolean isUserInRole(String role) {
                return userRoles.contains(role);
            }
        };
        request.setServletPath("/secure.do");
        request.setRequestURI("/secure.do");
        return request;
    }

    private void process(ModuleConfig module, MockHttpServletRequest request)
        throws Exception {
        request.setAttribute(Globals.MODULE_KEY, module);
        MockHttpServletResponse response = new MockHttpServletResponse();
        processor.process(request, response,
            (ActionMapping) module.findActionConfig("/secure"));
    }

    @Test
    void missingRoleReturns403AndSkipsAction() throws Exception {
        ModuleConfig module = moduleWithRoles("admin");
        MockHttpServletRequest request = request(Set.of());

        request.setAttribute(Globals.MODULE_KEY, module);
        MockHttpServletResponse response = new MockHttpServletResponse();
        processor.process(request, response,
            (ActionMapping) module.findActionConfig("/secure"));

        assertEquals(HttpServletResponse.SC_FORBIDDEN,
            response.getStatus());
        assertEquals(0, executions.get());
    }

    @Test
    void matchingRoleRunsAction() throws Exception {
        ModuleConfig module = moduleWithRoles("admin,editor");
        process(module, request(Set.of("editor")));

        assertEquals(1, executions.get());
    }

    @Test
    void mappingWithoutRolesRunsAction() throws Exception {
        ModuleConfig module = moduleWithRoles(null);
        process(module, request(Set.of()));

        assertEquals(1, executions.get());
    }

    static class CountingAction extends Action {

        private final AtomicInteger executions;

        CountingAction(AtomicInteger executions) {
            this.executions = executions;
        }

        @Override
        public ActionForward execute(ActionMapping mapping, ActionForm form,
            HttpServletRequest request, HttpServletResponse response) {
            executions.incrementAndGet();
            return null;
        }
    }
}
