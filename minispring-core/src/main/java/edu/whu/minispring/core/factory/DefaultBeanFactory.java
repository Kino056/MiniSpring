package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.annotation.Qualifier;
import edu.whu.minispring.core.aop.ProxyFactory;
import edu.whu.minispring.core.scope.PrototypeScope;
import edu.whu.minispring.core.scope.Scope;
import edu.whu.minispring.core.scope.ScopeType;
import edu.whu.minispring.core.scope.SingletonScope;

import java.lang.reflect.Parameter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

public final class DefaultBeanFactory implements BeanFactory, AutoCloseable {

    private enum State { NEW, RUNNING, CLOSED }

    private final BeanDefinitionRegistry registry = new BeanDefinitionRegistry();
    private final SingletonScope<BeanInstance> singletonScope = new SingletonScope<>();
    private final Map<ScopeType, Scope<BeanInstance>> scopes = Map.of(
            ScopeType.SINGLETON, singletonScope,
            ScopeType.PROTOTYPE, new PrototypeScope<>());
    private final Deque<String> creationPath = new ArrayDeque<>();
    private final BeanCreator creator;
    private State state = State.NEW;

    public DefaultBeanFactory(ProxyFactory proxyFactory) {
        this.creator = new BeanCreator(proxyFactory);
    }

    public void register(String name, Class<?> beanClass, ScopeType scope) {
        requireState(State.NEW);
        registry.register(name, beanClass, scope);
    }

    public void requireRegistrationState() {
        requireState(State.NEW);
    }

    public void start() {
        requireState(State.NEW);
        state = State.RUNNING;
    }

    @Override
    public Object getBean(String name) {
        requireState(State.RUNNING);
        return getInstance(registry.byName(name));
    }

    @Override
    public <T> T getBean(Class<T> type) {
        requireState(State.RUNNING);
        return getInstance(registry.byType(type), type);
    }

    private Object getInstance(BeanDefinition definition) {
        Scope<BeanInstance> scope = scopes.get(definition.scope());
        return scope.get(definition.name(), () -> create(definition)).exposedObject();
    }

    private <T> T getInstance(BeanDefinition definition, Class<T> type) {
        Object bean = getInstance(definition);
        if (!type.isInstance(bean)) {
            throw new IllegalStateException("Bean '" + definition.name() + "' cannot be exposed as "
                    + type.getName() + ". Request a business interface for a JDK proxy.");
        }
        return type.cast(bean);
    }

    private BeanInstance create(BeanDefinition definition) {
        String name = definition.name();
        if (creationPath.contains(name)) {
            throw new IllegalStateException("Circular dependency: " + String.join(" -> ", creationPath)
                    + " -> " + name);
        }
        creationPath.addLast(name);
        try {
            return creator.create(definition, this::resolveDependency);
        } finally {
            creationPath.removeLast();
        }
    }

    private Object resolveDependency(Parameter parameter) {
        Class<?> type = parameter.getType();
        Qualifier qualifier = parameter.getAnnotation(Qualifier.class);
        if (qualifier == null) {
            return getInstance(registry.byType(type), type);
        }
        BeanDefinition definition = registry.byName(qualifier.value());
        if (!type.isAssignableFrom(definition.beanClass())) {
            throw new IllegalStateException("Bean '" + definition.name() + "' is not assignable to "
                    + type.getName());
        }
        return getInstance(definition, type);
    }

    @Override
    public void close() {
        if (state == State.CLOSED) {
            return;
        }
        if (!creationPath.isEmpty()) {
            throw new IllegalStateException("Cannot close the context while creating a bean");
        }
        state = State.CLOSED;
        registry.clear();
        RuntimeException failure = null;
        // 即使一个销毁方法抛错，也继续清理先完成创建的单例。
        for (BeanInstance bean : singletonScope.drainInReverseOrder()) {
            try {
                bean.destroy();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    private void requireState(State expected) {
        if (state != expected) {
            throw new IllegalStateException("Context is " + state + ", expected " + expected);
        }
    }
}
