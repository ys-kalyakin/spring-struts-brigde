package org.apache.struts.spring;

import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.Test;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that the request pipeline invokes every overridable lifecycle
 * hook.
 */
class LifecycleHooksTest {

    @Test
    void customProcessorHooksRunInThePipeline() throws Exception {
        AtomicInteger executions = new AtomicInteger();
        RecordingProcessor processor = new RecordingProcessor(executions);

        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        ActionMapping mapping = new ActionMapping();
        mapping.setPath("/hooks");
        mapping.setType("org.apache.struts.fixtures.FixtureAction");
        module.addActionConfig(mapping);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/hooks.do");
        request.setAttribute(Globals.MODULE_KEY, module);

        processor.process(request, new MockHttpServletResponse(), mapping);

        assertTrue(processor.rolesCalled, "processRoles must run");
        assertTrue(processor.cachedMessagesCalled,
            "processCachedMessages must run");
        assertTrue(processor.forwardCalled, "processForward must run");
        assertTrue(processor.includeCalled, "processInclude must run");
        assertTrue(processor.actionCreateCalled,
            "processActionCreate must run");
        assertEquals(1, executions.get());
    }

    static class RecordingProcessor extends RequestProcessor {

        private final AtomicInteger executions;

        boolean rolesCalled;
        boolean cachedMessagesCalled;
        boolean forwardCalled;
        boolean includeCalled;
        boolean actionCreateCalled;

        RecordingProcessor(AtomicInteger executions) {
            super(new ActionServlet(), new StrutsInstanceResolver());
            this.executions = executions;
        }

        @Override
        protected boolean processRoles(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping)
            throws Exception {
            rolesCalled = true;
            return super.processRoles(request, response, mapping);
        }

        @Override
        protected void processCachedMessages(HttpServletRequest request,
            HttpServletResponse response) {
            cachedMessagesCalled = true;
            super.processCachedMessages(request, response);
        }

        @Override
        protected boolean processForward(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping)
            throws Exception {
            forwardCalled = true;
            return super.processForward(request, response, mapping);
        }

        @Override
        protected boolean processInclude(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping)
            throws Exception {
            includeCalled = true;
            return super.processInclude(request, response, mapping);
        }

        @Override
        protected Action processActionCreate(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping) {
            actionCreateCalled = true;
            return new CountingAction(executions);
        }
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
