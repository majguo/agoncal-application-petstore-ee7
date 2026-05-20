package org.agoncal.application.petstore.exception;

/**
 * Thrown when domain data is not valid. Preserved from the Java EE source
 * (package renamed from {@code exceptions} → {@code exception} per t2-architect §4.3).
 */
public class ValidationException extends RuntimeException {

    public ValidationException() {
        super();
    }

    public ValidationException(String message) {
        super(message);
    }
}
