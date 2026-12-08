package org.apache.struts.config;

import org.junit.jupiter.api.Test;

import org.apache.struts.action.ActionForm;
import org.apache.struts.action.DynaActionForm;
import org.apache.struts.fixtures.FixtureForm;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for form reuse and dynamic-form detection.
 */
class FormBeanConfigTest {

    private FormBeanConfig formConfig(String name, String type) {
        FormBeanConfig config = new FormBeanConfig();
        config.setName(name);
        config.setType(type);
        return config;
    }

    @Test
    void plainFormCanReuseMatchingInstance() {
        FormBeanConfig config =
            formConfig("testForm", FixtureForm.class.getName());

        assertFalse(config.getDynamic());
        assertTrue(config.canReuse(new FixtureForm()));
        assertFalse(config.canReuse(new DynaActionForm()));
        assertFalse(config.canReuse(null));
    }

    @Test
    void dynamicFormCanReuseMatchingInstance() {
        FormBeanConfig config = formConfig("dynaForm",
            DynaActionForm.class.getName());

        assertTrue(config.getDynamic());
        ActionForm form = config.createActionForm();
        assertTrue(config.canReuse(form));

        FormBeanConfig other = formConfig("otherForm",
            DynaActionForm.class.getName());
        assertFalse(other.canReuse(form));
    }
}
