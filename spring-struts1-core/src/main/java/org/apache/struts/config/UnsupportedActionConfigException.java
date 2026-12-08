package org.apache.struts.config;

/**
 * Thrown at startup when an action mapping relies on configuration the
 * engine does not implement. The message names the property, the offending
 * value, the action path, and the module.
 */
public class UnsupportedActionConfigException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnsupportedActionConfigException(String message) {
        super(message);
    }
}
