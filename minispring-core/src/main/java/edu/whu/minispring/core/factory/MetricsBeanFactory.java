package edu.whu.minispring.core.factory;

import java.util.Objects;

/**
 * BeanFactory decorator that counts only calls made through this outer entry point.
 */
public final class MetricsBeanFactory implements BeanFactory {

    private final BeanFactory delegate;
    private long totalRequests;
    private long successfulRequests;
    private long failedRequests;

    public MetricsBeanFactory(BeanFactory delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
    }

    @Override
    public Object getBean(String name) {
        return count(() -> delegate.getBean(name));
    }

    @Override
    public <T> T getBean(Class<T> type) {
        return count(() -> delegate.getBean(type));
    }

    public BeanAccessStats getBeanAccessStats() {
        return new BeanAccessStats(totalRequests, successfulRequests, failedRequests);
    }

    private <T> T count(BeanLookup<T> lookup) {
        totalRequests++;
        try {
            T bean = lookup.get();
            successfulRequests++;
            return bean;
        } catch (RuntimeException | Error exception) {
            failedRequests++;
            throw exception;
        }
    }

    @FunctionalInterface
    private interface BeanLookup<T> {

        T get();
    }
}
