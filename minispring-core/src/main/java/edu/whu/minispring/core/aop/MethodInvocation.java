package edu.whu.minispring.core.aop;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Objects;

/**
 * Per-call state for advancing an interceptor chain and invoking its target once.
 */
public final class MethodInvocation {

    private final Object target;
    private final Method method;
    private final Object[] arguments;
    private final List<MethodInterceptor> interceptors;
    private int nextInterceptorIndex;
    private boolean targetInvoked;

    public MethodInvocation(
            Object target,
            Method method,
            Object[] arguments,
            List<MethodInterceptor> interceptors) {
        this.target = Objects.requireNonNull(target, "target must not be null");
        this.method = Objects.requireNonNull(method, "method must not be null");
        this.arguments = arguments == null ? new Object[0] : arguments.clone();
        this.interceptors = List.copyOf(
                Objects.requireNonNull(interceptors, "interceptors must not be null"));
    }

    public Object proceed() throws Throwable {
        if (nextInterceptorIndex < interceptors.size()) {
            MethodInterceptor next = interceptors.get(nextInterceptorIndex++);
            return next.invoke(this);
        }
        if (targetInvoked) {
            throw new IllegalStateException("Target method has already been invoked: " + method);
        }
        targetInvoked = true;
        return invokeTarget(target, method, arguments);
    }

    static Object invokeTarget(Object target, Method method, Object[] arguments) throws Throwable {
        Object receiver = Modifier.isStatic(method.getModifiers()) ? null : target;
        try {
            // A public method can be declared on a package-private implementation.
            if (!method.canAccess(receiver)) {
                method.trySetAccessible();
            }
            return method.invoke(receiver, arguments);
        } catch (InvocationTargetException exception) {
            throw exception.getCause();
        } catch (IllegalAccessException | IllegalArgumentException | SecurityException exception) {
            throw new AopInvocationException("Failed to invoke target method: " + method, exception);
        }
    }

    public Object target() {
        return target;
    }

    public Method method() {
        return method;
    }

    public Object[] arguments() {
        return arguments.clone();
    }
}

