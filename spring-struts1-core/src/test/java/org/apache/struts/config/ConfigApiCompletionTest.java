package org.apache.struts.config;

import org.junit.jupiter.api.Test;

import org.apache.struts.Globals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the completed configuration API.
 */
class ConfigApiCompletionTest {

    @Test
    void forwardChainSettingsAreCopied() {
        ForwardConfig original = new ForwardConfig("next", "/next.jsp", false);
        original.setCatalog("catalog");
        original.setCommand("command");

        ForwardConfig copy = new ForwardConfig(original);

        assertEquals("catalog", copy.getCatalog());
        assertEquals("command", copy.getCommand());
    }

    @Test
    void formBeanRestrictedAndPropertyRemovalWork() {
        FormBeanConfig form = new FormBeanConfig();
        form.setName("form");
        form.setType("org.apache.struts.fixtures.FixtureForm");
        FormPropertyConfig property =
            new FormPropertyConfig("name", "java.lang.String", null);
        form.addFormPropertyConfig(property);

        assertFalse(form.isRestricted());
        form.setRestricted(true);
        assertTrue(form.isRestricted());

        form.removeFormPropertyConfig(property);
        assertNull(form.findFormPropertyConfig("name"));
    }

    @Test
    void moduleConfigRemovesMessageResources() {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        MessageResourcesConfig resources = new MessageResourcesConfig();
        resources.setKey("bundle");
        module.addMessageResourcesConfig(resources);

        module.removeMessageResourcesConfig(resources);

        assertNull(module.findMessageResourcesConfig("bundle"));
    }

    @Test
    void requestProcessorKeyIsAvailable() {
        assertEquals("org.apache.struts.action.REQUEST_PROCESSOR",
            Globals.REQUEST_PROCESSOR_KEY);
    }
}
