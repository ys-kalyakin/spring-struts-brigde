package org.apache.struts.config;

/**
 * Validates action-level configuration against the behavior this engine
 * implements. A property the engine would silently ignore fails startup
 * instead, mirroring the controller-configuration validation.
 */
public final class ActionConfigValidator {

    private static final String DEFAULT_CATALOG = "struts";

    private static final String DEFAULT_COMMAND = "servlet-standard";

    private ActionConfigValidator() {
    }

    /**
     * Validate every action mapping of the module.
     */
    public static void validate(ModuleConfig moduleConfig) {
        for (ActionConfig action : moduleConfig.findActionConfigs()) {
            validateChainProperty(action, moduleConfig, "catalog",
                action.getCatalog(), DEFAULT_CATALOG);
            validateChainProperty(action, moduleConfig, "command",
                action.getCommand(), DEFAULT_COMMAND);
            validateDispatcher(action, moduleConfig);
        }
    }

    private static void validateChainProperty(ActionConfig action,
        ModuleConfig moduleConfig, String property, String value,
        String defaultValue) {
        if (value == null || value.trim().isEmpty()
            || value.trim().equals(defaultValue)) {
            return;
        }
        throw new UnsupportedActionConfigException(describeModule(moduleConfig)
            + " action \"" + action.getPath() + "\" sets " + property
            + " to \"" + value.trim() + "\", which the engine does not"
            + " implement (commons-chain configuration has no meaning on the"
            + " engine). Remove the attribute or port the chain logic to"
            + " Spring MVC interceptors or filters.");
    }

    private static void validateDispatcher(ActionConfig action,
        ModuleConfig moduleConfig) {
        String dispatcher = action.getDispatcher();
        if (dispatcher == null || dispatcher.trim().isEmpty()) {
            return;
        }
        throw new UnsupportedActionConfigException(describeModule(moduleConfig)
            + " action \"" + action.getPath() + "\" sets dispatcher to \""
            + dispatcher.trim() + "\", which the engine cannot provide yet."
            + " Remove the attribute or use the built-in dispatch behavior.");
    }

    private static String describeModule(ModuleConfig moduleConfig) {
        String prefix = moduleConfig.getPrefix();
        return (prefix == null || prefix.isEmpty())
            ? "The default module" : "Module " + prefix;
    }
}
