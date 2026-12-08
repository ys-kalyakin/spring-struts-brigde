package org.apache.struts.tiles;

import org.junit.jupiter.api.Test;

import org.apache.struts.action.ActionServlet;
import org.apache.struts.config.ControllerConfigValidator;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Compile and startup coverage for the classic Tiles compatibility types.
 */
class TilesCompatibilityTest {

    @Test
    void classicTypesAreAvailable() {
        assertTrue(org.apache.struts.action.RequestProcessor.class
            .isAssignableFrom(TilesRequestProcessor.class));
        assertTrue(ActionServlet.class
            .isAssignableFrom(RedeployableActionServlet.class));
    }

    @Test
    void tilesProcessorClassIsAccepted() {
        ModuleConfig module = ModuleConfigFactory.createFactory()
            .createModuleConfig("");
        module.getControllerConfig().setProcessorClass(
            TilesRequestProcessor.class.getName());

        assertDoesNotThrow(() -> ControllerConfigValidator.validate(module));
    }
}
