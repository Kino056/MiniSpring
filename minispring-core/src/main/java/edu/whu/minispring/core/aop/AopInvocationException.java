package edu.whu.minispring.core.aop;

/**
 * Indicates a framework failure while invoking a target method.
 */
public final class AopInvocationException extends RuntimeException {

    public AopInvocationException(String message, Throwable cause) {
        super(message, cause);
    }
}

