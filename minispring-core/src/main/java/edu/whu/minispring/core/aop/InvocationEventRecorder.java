package edu.whu.minispring.core.aop;

/**
 * Receives observable AOP events. Implementations may store, log, or forward them.
 */
@FunctionalInterface
public interface InvocationEventRecorder {

    void record(InvocationEvent event);
}

