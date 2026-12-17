package edu.whu.minispring.core.aop;

import edu.whu.minispring.core.annotation.Monitored;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Creates JDK interface proxies for targets with public {@link Monitored} methods.
 */
public final class ProxyFactory {

    private final List<MethodInterceptor> interceptors;

    /**
     * Creates the required fixed chain: logging outside timing.
     */
    public ProxyFactory(InvocationEventRecorder recorder) {
        Objects.requireNonNull(recorder, "recorder must not be null");
        this.interceptors = List.of(
                new LoggingInterceptor(recorder),
                new TimingInterceptor(recorder));
    }

    /**
     * Returns the original target when it needs no enhancement; otherwise returns a JDK proxy.
     */
    public Object createProxyIfNeeded(Object target) {
        Objects.requireNonNull(target, "target must not be null");
        return prepareProxy(target.getClass()).apply(target);
    }

    /**
     * Checks the bean's proxy requirements before initialization.
     * The returned function creates the proxy once the target has been initialized.
     */
    public UnaryOperator<Object> prepareProxy(Class<?> targetClass) {
        Objects.requireNonNull(targetClass, "targetClass must not be null");
        if (!hasMonitoredPublicMethod(targetClass)) {
            return UnaryOperator.identity();
        }

        Class<?>[] interfaces = collectInterfaces(targetClass);
        if (interfaces.length == 0) {
            throw new AopConfigurationException(
                    "Bean " + targetClass.getName()
                            + " declares @Monitored methods but implements no interface for JDK proxying");
        }

        return target -> createProxy(target, targetClass, interfaces);
    }

    private Object createProxy(Object target, Class<?> targetClass, Class<?>[] interfaces) {
        ClassLoader classLoader = targetClass.getClassLoader();
        if (classLoader == null) {
            classLoader = ProxyFactory.class.getClassLoader();
        }
        try {
            return Proxy.newProxyInstance(classLoader, interfaces, (proxy, interfaceMethod, arguments) -> {
                if (interfaceMethod.getDeclaringClass() == Object.class) {
                    return invokeObjectMethod(proxy, target, interfaceMethod, arguments);
                }
                Method implementationMethod = resolveImplementationMethod(targetClass, interfaceMethod);
                if (!implementationMethod.isAnnotationPresent(Monitored.class)) {
                    return MethodInvocation.invokeTarget(target, implementationMethod, arguments);
                }
                MethodInvocation invocation = new MethodInvocation(
                        target, implementationMethod, arguments, interceptors);
                return invocation.proceed();
            });
        } catch (IllegalArgumentException exception) {
            throw new AopConfigurationException(
                    "Failed to create JDK proxy for bean " + targetClass.getName(), exception);
        }
    }

    private static Object invokeObjectMethod(
            Object proxy, Object target, Method method, Object[] arguments) {
        return switch (method.getName()) {
            case "equals" -> proxy == arguments[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> target.toString();
            default -> throw new IllegalStateException("Unsupported Object method: " + method);
        };
    }

    private static boolean hasMonitoredPublicMethod(Class<?> targetClass) {
        for (Method method : targetClass.getMethods()) {
            if (method.isAnnotationPresent(Monitored.class)) {
                return true;
            }
        }
        return false;
    }

    private static Method resolveImplementationMethod(Class<?> targetClass, Method interfaceMethod) {
        try {
            return targetClass.getMethod(interfaceMethod.getName(), interfaceMethod.getParameterTypes());
        } catch (NoSuchMethodException exception) {
            throw new AopConfigurationException(
                    "Cannot resolve public implementation method " + interfaceMethod + " on " + targetClass.getName(),
                    exception);
        }
    }

    private static Class<?>[] collectInterfaces(Class<?> targetClass) {
        Set<Class<?>> interfaces = new LinkedHashSet<>();
        for (Class<?> current = targetClass; current != null; current = current.getSuperclass()) {
            for (Class<?> interfaceType : current.getInterfaces()) {
                addInterfaceHierarchy(interfaceType, interfaces);
            }
        }
        return new ArrayList<>(interfaces).toArray(Class<?>[]::new);
    }

    private static void addInterfaceHierarchy(Class<?> interfaceType, Set<Class<?>> interfaces) {
        if (!interfaces.add(interfaceType)) {
            return;
        }
        for (Class<?> parent : interfaceType.getInterfaces()) {
            addInterfaceHierarchy(parent, interfaces);
        }
    }
}
