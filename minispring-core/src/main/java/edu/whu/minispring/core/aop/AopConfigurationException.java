package edu.whu.minispring.core.aop;

/**
 * Indicates that a target cannot be exposed using the supported JDK proxy model.
 */
public final class AopConfigurationException extends RuntimeException {

    public AopConfigurationException(String message) {
        super(message);
    }

    public AopConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}

