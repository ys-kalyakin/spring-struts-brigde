package org.apache.struts.action;

/**
 * Thrown when a cancel token is found in the request but the action mapping
 * is not declared cancellable.
 */
public class InvalidCancelException extends Exception {

    private static final long serialVersionUID = -7157652180106284134L;

    public InvalidCancelException() {
        super();
    }

    public InvalidCancelException(String message) {
        super(message);
    }
}
