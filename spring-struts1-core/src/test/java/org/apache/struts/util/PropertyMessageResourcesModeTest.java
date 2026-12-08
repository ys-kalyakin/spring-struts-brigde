package org.apache.struts.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Compile and behavior coverage for the message-resource compatibility hooks.
 */
class PropertyMessageResourcesModeTest {

    @Test
    void modeAndLoadLocaleHooksAreAccepted() {
        PropertyMessageResources resources =
            new PropertyMessageResources(new PropertyMessageResourcesFactory(),
                "test-messages");

        assertDoesNotThrow(() -> resources.setMode("jstl"));
        assertDoesNotThrow(() -> resources.setMode("resource"));
        assertDoesNotThrow(() -> resources.setMode("default"));
        assertDoesNotThrow(() -> resources.setMode(null));
        assertDoesNotThrow(() -> resources.loadLocale("de"));
    }
}
