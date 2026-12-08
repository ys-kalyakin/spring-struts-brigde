package org.apache.struts.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the action-level fail-fast validation.
 */
class ActionConfigValidatorTest {

    private ModuleConfig moduleWithAction(ActionConfig action) {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        action.setPath("/Submit");
        module.addActionConfig(action);
        return module;
    }

    @Test
    void classicDefaultsPass() {
        ActionConfig action = new ActionConfig();
        action.setCatalog("struts");
        action.setCommand("servlet-standard");

        assertDoesNotThrow(
            () -> ActionConfigValidator.validate(moduleWithAction(action)));
    }

    @Test
    void customCommandFailsWithPropertyValueAndPath() {
        ActionConfig action = new ActionConfig();
        action.setCommand("custom-chain");

        UnsupportedActionConfigException e = assertThrows(
            UnsupportedActionConfigException.class,
            () -> ActionConfigValidator.validate(moduleWithAction(action)));
        assertTrue(e.getMessage().contains("command"));
        assertTrue(e.getMessage().contains("custom-chain"));
        assertTrue(e.getMessage().contains("/Submit"));
        assertTrue(e.getMessage().contains("The default module"));
    }

    @Test
    void customCatalogFails() {
        ActionConfig action = new ActionConfig();
        action.setCatalog("custom-catalog");

        UnsupportedActionConfigException e = assertThrows(
            UnsupportedActionConfigException.class,
            () -> ActionConfigValidator.validate(moduleWithAction(action)));
        assertTrue(e.getMessage().contains("catalog"));
        assertTrue(e.getMessage().contains("custom-catalog"));
    }

    @Test
    void customDispatcherFailsWhileNoImplementationExists() {
        ActionConfig action = new ActionConfig();
        action.setDispatcher("com.example.CustomDispatcher");

        UnsupportedActionConfigException e = assertThrows(
            UnsupportedActionConfigException.class,
            () -> ActionConfigValidator.validate(moduleWithAction(action)));
        assertTrue(e.getMessage().contains("dispatcher"));
        assertTrue(e.getMessage().contains("com.example.CustomDispatcher"));
        assertTrue(e.getMessage().contains("/Submit"));
    }
}
