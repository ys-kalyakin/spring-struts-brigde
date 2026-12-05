package org.apache.struts.config;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.struts.spring.RequestProcessor;

/**
 * Validates the <code>&lt;controller&gt;</code> configuration of a module
 * against the controller properties this engine implements. The parser
 * accepts every attribute of the classic DTD, but the engine implements only
 * part of them; a property the engine ignores would otherwise be silently
 * skipped. A custom <code>processorClass</code> is accepted when it extends
 * the engine's {@link RequestProcessor}; a class the engine cannot use fails
 * startup instead of running without its logic.
 *
 * <p>Validation runs for every module at configuration registration, on both
 * startup paths that share the configuration parser.</p>
 */
public final class ControllerConfigValidator {

    private static final Logger LOG =
        LoggerFactory.getLogger(ControllerConfigValidator.class);

    /** The classic default request processor, implemented by the engine. */
    static final String DEFAULT_PROCESSOR_CLASS =
        "org.apache.struts.action.RequestProcessor";

    /** The Tiles request processor, implemented natively by the engine. */
    static final String TILES_PROCESSOR_CLASS =
        "org.apache.struts.tiles.TilesRequestProcessor";

    private static final Set<String> SUPPORTED_PROCESSOR_CLASSES =
        Set.of(DEFAULT_PROCESSOR_CLASS, TILES_PROCESSOR_CLASS);

    private static final String DEFAULT_CATALOG = "struts";

    private static final String DEFAULT_COMMAND = "servlet-standard";

    private static final int DEFAULT_BUFFER_SIZE = 4096;

    private ControllerConfigValidator() {
    }

    /**
     * Validate the controller configuration of the given module: fail for
     * properties the engine does not implement, warn for properties whose
     * only difference is tuning.
     *
     * @param moduleConfig the module configuration to validate
     * @throws UnsupportedControllerConfigException when the configuration
     *         relies on controller behavior the engine does not implement
     */
    public static void validate(ModuleConfig moduleConfig) {
        ControllerConfig controller = moduleConfig.getControllerConfig();
        String prefix = moduleConfig.getPrefix();
        validateProcessorClass(controller, prefix);
        validateChainSettings(controller, prefix);
        validateBufferSize(controller, prefix);
    }

    /**
     * Whether the value selects the built-in request lifecycle: absent,
     * empty, the classic default class, or the Tiles class.
     */
    public static boolean isBuiltInProcessorClass(String value) {
        if (value == null) {
            return true;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() || SUPPORTED_PROCESSOR_CLASSES.contains(trimmed);
    }

    private static void validateProcessorClass(ControllerConfig controller,
        String prefix) {
        String value = controller.getProcessorClass();
        if (isBuiltInProcessorClass(value)) {
            return;
        }
        String trimmed = value.trim();
        Class<?> clazz;
        try {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            clazz = (cl != null) ? cl.loadClass(trimmed)
                : Class.forName(trimmed);
        } catch (ClassNotFoundException | LinkageError e) {
            UnsupportedControllerConfigException failure =
                new UnsupportedControllerConfigException(
                    describeModule(prefix) + " sets processorClass to \""
                        + trimmed + "\", which cannot be loaded. Custom request"
                        + " processors must extend "
                        + RequestProcessor.class.getName()
                        + " (see the migration guide).");
            failure.initCause(e);
            throw failure;
        }
        if (!RequestProcessor.class.isAssignableFrom(clazz)) {
            throw new UnsupportedControllerConfigException(describeModule(prefix)
                + " sets processorClass to \"" + trimmed + "\", which does not"
                + " extend " + RequestProcessor.class.getName()
                + ". Custom request processors must extend that class"
                + " (see the migration guide).");
        }
    }

    private static void validateChainSettings(ControllerConfig controller,
        String prefix) {
        checkChainProperty(controller.getCatalog(), DEFAULT_CATALOG,
            "catalog", prefix);
        checkChainProperty(controller.getCommand(), DEFAULT_COMMAND,
            "command", prefix);
    }

    private static void checkChainProperty(String value, String expected,
        String property, String prefix) {
        if (value == null || value.trim().equals(expected)) {
            return;
        }
        throw new UnsupportedControllerConfigException(describeModule(prefix)
            + " sets " + property + " to \"" + value.trim()
            + "\", which the engine does not implement (commons-chain"
            + " configuration has no meaning on the engine). Remove the"
            + " attribute or port the chain logic to Spring MVC interceptors"
            + " or filters (see the migration guide).");
    }

    private static void validateBufferSize(ControllerConfig controller,
        String prefix) {
        if (controller.getBufferSize() == DEFAULT_BUFFER_SIZE) {
            return;
        }
        LOG.warn("{} sets bufferSize to {}, which the engine does not"
                + " implement; the application starts and uploads use the"
                + " container's multipart settings instead.",
            describeModule(prefix), controller.getBufferSize());
    }

    private static String describeModule(String prefix) {
        return prefix.isEmpty() ? "The default module" : "Module " + prefix;
    }
}
