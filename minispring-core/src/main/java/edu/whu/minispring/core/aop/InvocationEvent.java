package edu.whu.minispring.core.aop;

import java.util.Objects;

/**
 * An observable event emitted by the built-in interceptor chain.
 * A negative duration means that the event does not carry timing information.
 */
public record InvocationEvent(String phase, String methodName, long elapsedNanos) {

    public static final long NO_DURATION = -1L;

    public InvocationEvent {
        Objects.requireNonNull(phase, "phase must not be null");
        Objects.requireNonNull(methodName, "methodName must not be null");
        if (phase.isBlank()) {
            throw new IllegalArgumentException("phase must not be blank");
        }
        if (methodName.isBlank()) {
            throw new IllegalArgumentException("methodName must not be blank");
        }
        if (elapsedNanos < NO_DURATION) {
            throw new IllegalArgumentException("elapsedNanos must be -1 or non-negative");
        }
    }

    public static InvocationEvent phase(String phase, String methodName) {
        return new InvocationEvent(phase, methodName, NO_DURATION);
    }

    public static InvocationEvent timing(String phase, String methodName, long elapsedNanos) {
        return new InvocationEvent(phase, methodName, elapsedNanos);
    }
}

