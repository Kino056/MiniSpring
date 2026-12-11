package edu.whu.minispring.core;

import edu.whu.minispring.core.aop.InMemoryInvocationEventRecorder;
import edu.whu.minispring.core.aop.InvocationEvent;
import edu.whu.minispring.core.aop.ProxyFactory;
import edu.whu.minispring.core.factory.BeanAccessStats;
import edu.whu.minispring.core.factory.DefaultBeanFactory;
import edu.whu.minispring.core.factory.MetricsBeanFactory;
import edu.whu.minispring.core.scan.ComponentScanner;
import edu.whu.minispring.core.scope.ScopeType;

import java.util.List;

public final class MiniApplicationContext implements AutoCloseable {

    private final InMemoryInvocationEventRecorder eventRecorder = new InMemoryInvocationEventRecorder();
    private final DefaultBeanFactory factory = new DefaultBeanFactory(new ProxyFactory(this::recordEvent));
    private final MetricsBeanFactory metrics = new MetricsBeanFactory(factory);
    private final ComponentScanner componentScanner = new ComponentScanner();

    public synchronized void register(String name, Class<?> beanClass, ScopeType scope) {
        factory.register(name, beanClass, scope);
    }

    public synchronized void scan(String basePackage) {
        factory.requireRegistrationState();
        for (Class<?> componentType : componentScanner.scan(basePackage)) {
            register(componentScanner.beanName(componentType), componentType, ScopeType.SINGLETON);
        }
    }

    public synchronized void start() {
        factory.start();
    }

    public synchronized Object getBean(String name) {
        return metrics.getBean(name);
    }

    public synchronized <T> T getBean(Class<T> type) {
        return metrics.getBean(type);
    }

    public synchronized BeanAccessStats getBeanAccessStats() {
        return metrics.getBeanAccessStats();
    }

    public List<InvocationEvent> getInvocationEvents() {
        synchronized (eventRecorder) {
            return eventRecorder.snapshot();
        }
    }

    @Override
    public synchronized void close() {
        factory.close();
    }

    private void recordEvent(InvocationEvent event) {
        synchronized (eventRecorder) {
            eventRecorder.record(event);
        }
    }
}
