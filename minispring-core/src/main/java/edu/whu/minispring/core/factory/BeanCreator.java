package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.aop.ProxyFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.function.Function;

final class BeanCreator {

    private final ProxyFactory proxyFactory;

    BeanCreator(ProxyFactory proxyFactory) {
        this.proxyFactory = proxyFactory;
    }

    BeanInstance create(BeanDefinition definition, Function<Parameter, Object> resolveDependency) {
        Class<?> beanClass = definition.beanClass();
        Constructor<?>[] constructors = beanClass.getConstructors();
        if (Modifier.isAbstract(beanClass.getModifiers()) || constructors.length != 1) {
            throw new IllegalStateException("Bean '" + definition.name()
                    + "' must be a concrete class with exactly one public constructor");
        }

        Constructor<?> constructor = constructors[0];
        LifecycleCallbacks callbacks = LifecycleCallbacks.inspect(beanClass);
        Object[] arguments = Arrays.stream(constructor.getParameters()).map(resolveDependency).toArray();
        Object target = construct(definition.name(), constructor, arguments);
        // 生命周期方法作用于目标对象，容器对外返回代理对象。
        callbacks.initialize(target);
        return new BeanInstance(target, proxyFactory.createProxyIfNeeded(target), callbacks);
    }

    private static Object construct(String name, Constructor<?> constructor, Object[] arguments) {
        try {
            if (!constructor.canAccess(null)) {
                constructor.trySetAccessible();
            }
            return constructor.newInstance(arguments);
        } catch (InvocationTargetException exception) {
            throw new IllegalStateException("Constructor failed for bean '" + name + "'", exception.getCause());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot construct bean '" + name + "'", exception);
        }
    }
}
