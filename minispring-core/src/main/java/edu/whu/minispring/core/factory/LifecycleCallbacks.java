package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.annotation.Destroy;
import edu.whu.minispring.core.annotation.Init;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

record LifecycleCallbacks(Method init, Method destroy) {

    static LifecycleCallbacks inspect(Class<?> beanClass) {
        for (Class<?> current = beanClass; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers())
                        && (method.isAnnotationPresent(Init.class) || method.isAnnotationPresent(Destroy.class))) {
                    throw new IllegalStateException("Lifecycle method must be public: " + method);
                }
            }
        }
        Method[] methods = beanClass.getMethods();
        return new LifecycleCallbacks(find(methods, Init.class), find(methods, Destroy.class));
    }

    void initialize(Object target) {
        invoke(init, target);
    }

    void destroy(Object target) {
        invoke(destroy, target);
    }

    private static Method find(Method[] methods, Class<? extends Annotation> annotation) {
        Method callback = null;
        for (Method method : methods) {
            if (method.isBridge() || !method.isAnnotationPresent(annotation)) {
                continue;
            }
            if (Modifier.isStatic(method.getModifiers()) || method.getParameterCount() != 0
                    || method.getReturnType() != void.class) {
                throw new IllegalStateException("Lifecycle method must be a no-arg instance method returning void: "
                        + method);
            }
            if (callback != null) {
                throw new IllegalStateException("Multiple @" + annotation.getSimpleName()
                        + " methods: " + callback + " and " + method);
            }
            callback = method;
        }
        return callback;
    }

    private static void invoke(Method method, Object target) {
        if (method == null) {
            return;
        }
        try {
            if (!method.canAccess(target)) {
                method.trySetAccessible();
            }
            method.invoke(target);
        } catch (InvocationTargetException exception) {
            throw new IllegalStateException("Lifecycle method failed: " + method, exception.getCause());
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot invoke lifecycle method: " + method, exception);
        }
    }
}
