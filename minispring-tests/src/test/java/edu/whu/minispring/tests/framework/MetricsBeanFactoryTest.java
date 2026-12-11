package edu.whu.minispring.tests.framework;

import edu.whu.minispring.core.factory.BeanAccessStats;
import edu.whu.minispring.core.factory.BeanFactory;
import edu.whu.minispring.core.factory.MetricsBeanFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MetricsBeanFactoryTest {

    @Test
    @DisplayName("T12: two successful lookups and one failed lookup produce (3, 2, 1)")
    void countsSuccessfulAndFailedExternalRequests() {
        Object service = new Object();
        StubBeanFactory delegate = new StubBeanFactory();
        delegate.register("service", service);
        delegate.registerType(Object.class, service);
        MetricsBeanFactory metrics = new MetricsBeanFactory(delegate);

        assertSame(service, metrics.getBean("service"));
        assertSame(service, metrics.getBean(Object.class));
        MissingBeanException thrown = assertThrows(
                MissingBeanException.class,
                () -> metrics.getBean("missing"));

        assertSame(delegate.missingBeanException(), thrown);
        assertEquals(new BeanAccessStats(3, 2, 1), metrics.getBeanAccessStats());
    }

    @Test
    @DisplayName("T13 contract: internal dependency resolution is not counted as another external request")
    void internalDependencyLookupIsNotCounted() {
        RecursiveBeanFactory delegate = new RecursiveBeanFactory();
        MetricsBeanFactory metrics = new MetricsBeanFactory(delegate);

        ServiceWithDependency service = (ServiceWithDependency) metrics.getBean("service");

        assertSame(delegate.dependency(), service.dependency());
        assertEquals(2, delegate.internalLookupCount());
        assertEquals(new BeanAccessStats(1, 1, 0), metrics.getBeanAccessStats());
    }

    @Test
    @DisplayName("T13 contract: decorator preserves singleton, prototype, and exposed proxy identities")
    void decoratorReturnsDelegateObjectsWithoutChangingTheirSemantics() {
        BehaviorBeanFactory delegate = new BehaviorBeanFactory();
        MetricsBeanFactory metrics = new MetricsBeanFactory(delegate);

        assertSame(metrics.getBean("singleton"), metrics.getBean("singleton"));
        assertNotSame(metrics.getBean("prototype"), metrics.getBean("prototype"));
        assertSame(delegate.exposedProxy(), metrics.getBean("proxy"));

        assertEquals(new BeanAccessStats(5, 5, 0), metrics.getBeanAccessStats());
    }

    @Test
    @DisplayName("Reading metrics snapshots does not count as a Bean request")
    void readingStatsDoesNotChangeCounters() {
        MetricsBeanFactory metrics = new MetricsBeanFactory(new StubBeanFactory());

        BeanAccessStats first = metrics.getBeanAccessStats();
        BeanAccessStats second = metrics.getBeanAccessStats();
        assertThrows(MissingBeanException.class, () -> metrics.getBean("missing"));

        assertEquals(new BeanAccessStats(0, 0, 0), first);
        assertEquals(first, second);
        assertEquals(new BeanAccessStats(1, 0, 1), metrics.getBeanAccessStats());
    }

    private static final class StubBeanFactory implements BeanFactory {

        private final Map<String, Object> byName = new HashMap<>();
        private final Map<Class<?>, Object> byType = new HashMap<>();
        private final MissingBeanException missingBeanException =
                new MissingBeanException("No matching bean");

        void register(String name, Object bean) {
            byName.put(name, bean);
        }

        void registerType(Class<?> type, Object bean) {
            byType.put(type, bean);
        }

        MissingBeanException missingBeanException() {
            return missingBeanException;
        }

        @Override
        public Object getBean(String name) {
            Object bean = byName.get(name);
            if (bean == null) {
                throw missingBeanException;
            }
            return bean;
        }

        @Override
        public <T> T getBean(Class<T> type) {
            Object bean = byType.get(type);
            if (bean == null) {
                throw missingBeanException;
            }
            return type.cast(bean);
        }
    }

    private static final class RecursiveBeanFactory implements BeanFactory {

        private final Object dependency = new Object();
        private int internalLookupCount;

        @Override
        public Object getBean(String name) {
            return switch (name) {
                case "service" -> {
                    internalLookupCount++;
                    yield new ServiceWithDependency(resolveDependencyInternally());
                }
                case "dependency" -> {
                    internalLookupCount++;
                    yield dependency;
                }
                default -> throw new MissingBeanException("No bean named " + name);
            };
        }

        private Object resolveDependencyInternally() {
            return getBean("dependency");
        }

        @Override
        public <T> T getBean(Class<T> type) {
            throw new MissingBeanException("No bean of type " + type.getName());
        }

        Object dependency() {
            return dependency;
        }

        int internalLookupCount() {
            return internalLookupCount;
        }
    }

    private static final class BehaviorBeanFactory implements BeanFactory {

        private final Object singleton = new Object();
        private final Object exposedProxy = new Object();

        @Override
        public Object getBean(String name) {
            return switch (name) {
                case "singleton" -> singleton;
                case "prototype" -> new Object();
                case "proxy" -> exposedProxy;
                default -> throw new MissingBeanException("No bean named " + name);
            };
        }

        @Override
        public <T> T getBean(Class<T> type) {
            throw new MissingBeanException("No bean of type " + type.getName());
        }

        Object exposedProxy() {
            return exposedProxy;
        }
    }

    private record ServiceWithDependency(Object dependency) {
    }

    private static final class MissingBeanException extends RuntimeException {

        private MissingBeanException(String message) {
            super(message);
        }
    }
}
