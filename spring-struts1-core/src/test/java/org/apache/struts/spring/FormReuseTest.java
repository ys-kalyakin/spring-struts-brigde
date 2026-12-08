package org.apache.struts.spring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;

import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.action.DynaActionForm;
import org.apache.struts.config.FormBeanConfig;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;
import org.apache.struts.fixtures.FixtureForm;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for session form compatibility on reuse.
 */
class FormReuseTest {

    private GenericApplicationContext context;

    private RequestProcessor processor;

    private ModuleConfig module;

    private ActionMapping mapping;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.refresh();
        StrutsInstanceResolver resolver = new StrutsInstanceResolver();
        resolver.setApplicationContext(context);
        processor = new RequestProcessor(new ActionServlet(), resolver);

        module = ModuleConfigFactory.createFactory().createModuleConfig("");
        FormBeanConfig form = new FormBeanConfig();
        form.setName("testForm");
        form.setType(FixtureForm.class.getName());
        module.addFormBeanConfig(form);

        mapping = new ActionMapping();
        mapping.setPath("/form");
        mapping.setName("testForm");
    }

    @Test
    void compatibleSessionFormIsReused() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        FixtureForm existing = new FixtureForm();
        request.getSession().setAttribute("testForm", existing);

        ActionForm result = processor.processActionForm(request, mapping,
            module);

        assertSame(existing, result);
    }

    @Test
    void incompatibleSessionFormIsReplaced() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        DynaActionForm existing = new DynaActionForm();
        request.getSession().setAttribute("testForm", existing);

        ActionForm result = processor.processActionForm(request, mapping,
            module);

        assertInstanceOf(FixtureForm.class, result);
        assertNotSame(existing, result);
        assertSame(result, request.getSession().getAttribute("testForm"));
    }
}
