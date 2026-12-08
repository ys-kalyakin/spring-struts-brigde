package org.apache.struts.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the action-level lifecycle configuration.
 */
class ActionConfigTest {

    @Test
    void lifecycleDefaultsMatchTheClassicValues() {
        ActionConfig config = new ActionConfig();

        assertTrue(config.isSingleton());
        assertEquals(PopulateEvent.ALL, config.getPopulate());
        assertArrayEquals(new String[] {PopulateEvent.ALL},
            config.getPopulateNames());
        assertEquals(PopulateEvent.ALL, config.getReset());
        assertArrayEquals(new String[] {PopulateEvent.ALL},
            config.getResetNames());
        assertNull(config.getDispatcher());
        assertNull(config.getCatalog());
        assertNull(config.getCommand());
    }

    @Test
    void lifecycleSettersStoreValuesAndSelectors() {
        ActionConfig config = new ActionConfig();
        config.setSingleton(false);
        config.setPopulate("request,forward");
        config.setReset(PopulateEvent.NONE);
        config.setDispatcher("com.example.Dispatcher");
        config.setCatalog("custom");
        config.setCommand("custom-command");

        assertFalse(config.isSingleton());
        assertEquals("request,forward", config.getPopulate());
        assertArrayEquals(new String[] {"request", "forward"},
            config.getPopulateNames());
        assertEquals(PopulateEvent.NONE, config.getReset());
        assertArrayEquals(new String[] {PopulateEvent.NONE},
            config.getResetNames());
        assertEquals("com.example.Dispatcher", config.getDispatcher());
        assertEquals("custom", config.getCatalog());
        assertEquals("custom-command", config.getCommand());
    }

    @Test
    void inheritanceCopiesChainSettingsOnlyWhenUnset() throws Exception {
        ActionConfig base = new ActionConfig();
        base.setCatalog("base-catalog");
        base.setCommand("base-command");

        ActionConfig child = new ActionConfig();
        child.inheritFrom(base);

        assertEquals("base-catalog", child.getCatalog());
        assertEquals("base-command", child.getCommand());
    }
}
