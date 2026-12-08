package org.apache.struts.spring;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

import org.apache.struts.Globals;
import org.apache.struts.action.Action;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.FormBeanConfig;
import org.apache.struts.config.impl.ModuleConfigImpl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the per-module custom request processor extension: selection,
 * initialization, dependency injection, lifecycle and action hook.
 */
class RequestProcessorExtensionTest {

    static final List<CustomProcessor> INSTANCES = new CopyOnWriteArrayList<>();

    static final List<String> INJECTED_VALUES = new CopyOnWriteArrayList<>();

    static final AtomicInteger DESTROYED = new AtomicInteger();

    static final AtomicInteger ACTION_PERFORMS = new AtomicInteger();

    static final AtomicInteger ACTION_EXECUTIONS = new AtomicInteger();

    static final List<Boolean> POST_CONSTRUCT_CONTEXT =
        new CopyOnWriteArrayList<>();

    private AnnotationConfigWebApplicationContext context;

    private StrutsHandlerAdapter adapter;

    @BeforeEach
    void setUp() {
        INSTANCES.clear();
        INJECTED_VALUES.clear();
        DESTROYED.set(0);
        ACTION_PERFORMS.set(0);
        ACTION_EXECUTIONS.set(0);
        POST_CONSTRUCT_CONTEXT.clear();

        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(GreetingService.class);
        context.refresh();

        ActionServlet servlet = new ActionServlet();
        servlet.setApplicationContext(context);
        StrutsInstanceResolver resolver = new StrutsInstanceResolver();
        resolver.setApplicationContext(context);
        adapter = new StrutsHandlerAdapter(servlet, resolver);
        adapter.setServletContext(new MockServletContext());
    }

    @AfterEach
    void tearDown() {
        adapter.destroy();
        context.close();
    }

    @Test
    void customProcessorServesOnlyItsModuleAndIsDestroyed() throws Exception {
        ModuleConfigImpl defaultModule = module("",
            CustomProcessor.class.getName());
        ModuleConfigImpl exerciseModule = module("/exercise",
            CustomProcessor.class.getName());

        MockHttpServletResponse defaultResponse = handle(defaultModule);
        MockHttpServletResponse exerciseResponse = handle(exerciseModule);

        assertEquals("custom:", defaultResponse.getContentAsString());
        assertEquals("custom:/exercise", exerciseResponse.getContentAsString());
        assertEquals(2, INSTANCES.size(), "one processor per module");
        assertNotSame(INSTANCES.get(0), INSTANCES.get(1),
            "modules must not share a processor instance");
        assertEquals(List.of("hello", "hello"), INJECTED_VALUES,
            "both processors received their Spring dependency");

        adapter.destroy();
        assertEquals(2, DESTROYED.get(),
            "custom processors are destroyed at shutdown");
    }

    @Test
    void processorReceivesSpringDependencies() throws Exception {
        ModuleConfigImpl module = module("",
            CustomProcessor.class.getName());

        handle(module);

        assertEquals(List.of("hello"), INJECTED_VALUES,
            "the Spring dependency must be injected before the first request");
    }

    @Test
    void servletContextIsAvailableBeforeInit() throws Exception {
        handle(module("", CustomProcessor.class.getName()));

        assertEquals(List.of(true), POST_CONSTRUCT_CONTEXT,
            "ServletContextAware must run during createBean");
    }

    @Test
    void concurrentFirstRequestsInitializeOneProcessor() throws Exception {
        ModuleConfigImpl module = module("",
            CustomProcessor.class.getName());
        int requests = 8;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(requests);
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        try {
            for (int i = 0; i < requests; i++) {
                pool.execute(() -> {
                    try {
                        start.await();
                        handle(module);
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertTrue(done.await(10, TimeUnit.SECONDS),
                "requests did not finish");
        } finally {
            pool.shutdownNow();
        }

        assertEquals(1, INSTANCES.size(),
            "concurrent first requests must initialize one processor");
    }

    @Test
    void actionPerformHookReplacesActionInvocation() throws Exception {
        ModuleConfigImpl module = module("",
            ActionReplacingProcessor.class.getName());
        ActionMapping mapping =
            (ActionMapping) module.findActionConfig("/test");
        MockHttpServletRequest request = request(module);
        MockHttpServletResponse response = new MockHttpServletResponse();

        adapter.handle(request, response, mapping);

        assertEquals(1, ACTION_PERFORMS.get(),
            "the custom action hook must run");
        assertEquals(0, ACTION_EXECUTIONS.get(),
            "the built-in action invocation must not run");
        assertEquals("/done.jsp", response.getForwardedUrl(),
            "the hook result is processed as an ordinary forward");
    }

    private MockHttpServletResponse handle(ModuleConfigImpl module)
        throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        adapter.handle(request(module), response,
            (ActionMapping) module.findActionConfig("/test"));
        return response;
    }

    private MockHttpServletRequest request(ModuleConfigImpl module) {
        MockHttpServletRequest request =
            new MockHttpServletRequest("GET", "/test.do");
        request.setServletPath("/test.do");
        request.setAttribute(Globals.MODULE_KEY, module);
        return request;
    }

    private ModuleConfigImpl module(String prefix, String processorClass) {
        ModuleConfigImpl module = new ModuleConfigImpl(prefix);
        module.getControllerConfig().setProcessorClass(processorClass);
        FormBeanConfig form = new FormBeanConfig();
        form.setName("testForm");
        form.setType(ActionForm.class.getName());
        module.addFormBeanConfig(form);
        ActionMapping mapping = new ActionMapping();
        mapping.setPath("/test");
        mapping.setType(RecordingAction.class.getName());
        module.addActionConfig(mapping);
        return module;
    }

    public static class GreetingService {

        public String value() {
            return "hello";
        }
    }

    public static class CustomProcessor extends RequestProcessor {

        @Autowired
        private GreetingService greetingService;

        @PostConstruct
        void captureServletContext() {
            POST_CONSTRUCT_CONTEXT.add(servletContext != null);
        }

        @Override
        public void init(ActionServlet actionServlet,
            org.apache.struts.config.ModuleConfig moduleConfig,
            jakarta.servlet.ServletContext servletContext,
            StrutsInstanceResolver instanceResolver) {
            super.init(actionServlet, moduleConfig, servletContext,
                instanceResolver);
            INSTANCES.add(this);
        }

        @Override
        protected boolean processPreprocess(HttpServletRequest request,
            HttpServletResponse response) throws Exception {
            INJECTED_VALUES.add(greetingService == null
                ? "null" : greetingService.value());
            response.getWriter().write("custom:" + moduleConfig.getPrefix());
            return false;
        }

        @Override
        public void destroy() {
            DESTROYED.incrementAndGet();
        }
    }

    public static class ActionReplacingProcessor extends RequestProcessor {

        @Override
        protected ActionForward processActionPerform(
            HttpServletRequest request, HttpServletResponse response,
            Action action, ActionForm form, ActionMapping mapping) {
            ACTION_PERFORMS.incrementAndGet();
            return new ActionForward("/done.jsp");
        }
    }

    public static class RecordingAction extends Action {

        @Override
        public ActionForward execute(ActionMapping mapping, ActionForm form,
            HttpServletRequest request, HttpServletResponse response) {
            ACTION_EXECUTIONS.incrementAndGet();
            return null;
        }
    }
}
