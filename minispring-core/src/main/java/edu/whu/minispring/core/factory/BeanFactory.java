package edu.whu.minispring.core.factory;

/**
 * Common lookup contract shared by the default factory and its metrics decorator.
 */
public interface BeanFactory {

    Object getBean(String name);

    <T> T getBean(Class<T> type);
}

