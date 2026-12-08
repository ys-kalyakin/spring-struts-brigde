package org.apache.struts.action;

import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

import org.apache.struts.Globals;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;
import org.apache.struts.spring.StrutsInstanceResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the classic RequestProcessor compatibility subclass and its
 * shared hooks.
 */
class ClassicRequestProcessorTest {

    @Test
    void classicSubclassHooksRun() throws Exception {
        AtomicInteger roles = new AtomicInteger();
        AtomicInteger created = new AtomicInteger();
        AtomicInteger executed = new AtomicInteger();

        TestProcessor processor =
            new TestProcessor(roles, created, executed);
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        ActionMapping mapping = new ActionMapping();
        mapping.setPath("/classic");
        mapping.setType(CountingAction.class.getName());
        module.addActionConfig(mapping);

        ActionServlet servlet = new ActionServlet();
        processor.init(servlet, module, new MockServletContext(),
            new StrutsInstanceResolver());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(Globals.MODULE_KEY, module);

        processor.process(request, new MockHttpServletResponse(), mapping);

        assertEquals(1, roles.get());
        assertEquals(1, created.get());
        assertEquals(1, executed.get());
    }

    @Test
    void classicProcessorIsAcceptedAsProcessorClass() {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        module.getControllerConfig().setProcessorClass(
            TestProcessor.class.getName());

        org.apache.struts.config.ControllerConfigValidator
            .validate(module);

        assertTrue(org.apache.struts.spring.RequestProcessor.class
            .isAssignableFrom(TestProcessor.class));
    }

    static class TestProcessor extends RequestProcessor {

        private final AtomicInteger roles;
        private final AtomicInteger created;
        private final AtomicInteger executed;

        TestProcessor(AtomicInteger roles, AtomicInteger created,
            AtomicInteger executed) {
            this.roles = roles;
            this.created = created;
            this.executed = executed;
        }

        @Override
        protected boolean processRoles(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping)
            throws Exception {
            roles.incrementAndGet();
            return true;
        }

        @Override
        protected Action processActionCreate(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping) {
            created.incrementAndGet();
            return new CountingAction(executed);
        }
    }

    static class CountingAction extends Action {

        private final AtomicInteger executed;

        CountingAction(AtomicInteger executed) {
            this.executed = executed;
        }

        @Override
        public ActionForward execute(ActionMapping mapping, ActionForm form,
            HttpServletRequest request, HttpServletResponse response) {
            executed.incrementAndGet();
            return null;
        }
    }
}
