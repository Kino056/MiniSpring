package edu.whu.minispring.core.aop;

/**
 * One link in the method-interception responsibility chain.
 */
@FunctionalInterface
public interface MethodInterceptor {

    Object invoke(MethodInvocation invocation) throws Throwable;
}

