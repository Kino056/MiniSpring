package edu.whu.minispring.tests.framework;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.aop.AopConfigurationException;
import edu.whu.minispring.core.aop.InMemoryInvocationEventRecorder;
import edu.whu.minispring.core.aop.InvocationEvent;
import edu.whu.minispring.core.aop.InvocationEventRecorder;
import edu.whu.minispring.core.aop.ProxyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AopFrameworkTest {

    private InMemoryInvocationEventRecorder recorder;
    private SampleService target;
    private SampleOperations proxy;

    @BeforeEach
    void setUp() {
        recorder = new InMemoryInvocationEventRecorder();
        target = new SampleService(recorder);
        proxy = assertInstanceOf(
                SampleOperations.class,
                new ProxyFactory(recorder).createProxyIfNeeded(target));
    }

    @Test
    @DisplayName("T09: monitored call uses logging outside timing and invokes target once")
    void monitoredMethodUsesRequiredInterceptorOrder() {
        String result = proxy.monitored("book");

        assertEquals("handled:book", result);
        assertEquals(1, target.monitoredCalls());
        assertEquals(
                List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"),
                phases());

        InvocationEvent timingEnd = recorder.snapshot().get(3);
        assertEquals("monitored", timingEnd.methodName());
        assertTrue(timingEnd.elapsedNanos() >= 0L);
    }

    @Test
    @DisplayName("T09: unmonitored and Object methods bypass the interceptor chain")
    void unmonitoredAndObjectMethodsBypassInterceptors() {
        assertEquals("plain", proxy.plain());
        assertSame(proxy, proxy);
        assertTrue(proxy.equals(proxy));
        assertFalse(proxy.equals(target));
        assertEquals(System.identityHashCode(proxy), proxy.hashCode());
        assertEquals(target.toString(), proxy.toString());

        assertEquals(1, target.plainCalls());
        assertTrue(recorder.snapshot().isEmpty());
    }

    @Test
    @DisplayName("T10: original runtime exception escapes while both finally events remain")
    void originalExceptionIsPropagatedAndFinallyEventsRemain() {
        IllegalStateException thrown = assertThrows(IllegalStateException.class, proxy::fail);

        assertSame(target.failure(), thrown);
        assertEquals(1, target.failureCalls());
        assertEquals(
                List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"),
                phases());
    }

    @Test
    @DisplayName("T11 contract: a proxy is injectable by interface but not by implementation class")
    void proxyCanBeConsumedThroughItsBusinessInterface() {
        assertTrue(Proxy.isProxyClass(proxy.getClass()));
        assertFalse(proxy instanceof SampleService);

        InterfaceConsumer consumer = new InterfaceConsumer(proxy);
        assertEquals("handled:dependency", consumer.invokeDependency());
        assertEquals(
                List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"),
                phases());
    }

    @Test
    @DisplayName("Each proxy call owns a fresh MethodInvocation context")
    void repeatedCallsUseIndependentInvocationContexts() {
        assertEquals("handled:first", proxy.monitored("first"));
        assertEquals("handled:second", proxy.monitored("second"));

        List<String> expectedCall =
                List.of("log-enter", "timer-start", "target", "timer-end", "log-exit");
        assertEquals(expectedCall, phases().subList(0, 5));
        assertEquals(expectedCall, phases().subList(5, 10));
        assertEquals(2, target.monitoredCalls());
    }

    @Test
    @DisplayName("Invocation event snapshots are immutable and do not change after later calls")
    void invocationEventsAreSnapshots() {
        proxy.monitored("first");
        List<InvocationEvent> snapshot = recorder.snapshot();

        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.add(InvocationEvent.phase("unexpected", "monitored")));
        proxy.monitored("second");

        assertEquals(5, snapshot.size());
        assertEquals(10, recorder.snapshot().size());
    }

    @Test
    @DisplayName("Supplemental error: monitored target without interface is rejected")
    void monitoredClassWithoutInterfaceIsRejected() {
        AopConfigurationException exception = assertThrows(
                AopConfigurationException.class,
                () -> new ProxyFactory(recorder).createProxyIfNeeded(new NoInterfaceService()));

        assertTrue(exception.getMessage().contains("implements no interface"));
    }

    @Test
    @DisplayName("A target without monitored methods is returned unchanged")
    void unmonitoredTargetIsReturnedUnchanged() {
        PlainObject plainObject = new PlainObject();

        Object exposed = new ProxyFactory(recorder).createProxyIfNeeded(plainObject);

        assertSame(plainObject, exposed);
    }

    private List<String> phases() {
        return recorder.snapshot().stream().map(InvocationEvent::phase).toList();
    }

    public interface SampleOperations {

        String monitored(String value);

        String plain();

        void fail();
    }

    public static final class SampleService implements SampleOperations {

        private final InvocationEventRecorder recorder;
        private final IllegalStateException failure = new IllegalStateException("business failure");
        private int monitoredCalls;
        private int plainCalls;
        private int failureCalls;

        public SampleService(InvocationEventRecorder recorder) {
            this.recorder = recorder;
        }

        @Override
        @Monitored
        public String monitored(String value) {
            monitoredCalls++;
            recorder.record(InvocationEvent.phase("target", "monitored"));
            return "handled:" + value;
        }

        @Override
        public String plain() {
            plainCalls++;
            return "plain";
        }

        @Override
        @Monitored
        public void fail() {
            failureCalls++;
            recorder.record(InvocationEvent.phase("target", "fail"));
            throw failure;
        }

        public int monitoredCalls() {
            return monitoredCalls;
        }

        public int plainCalls() {
            return plainCalls;
        }

        public int failureCalls() {
            return failureCalls;
        }

        public IllegalStateException failure() {
            return failure;
        }
    }

    public static final class InterfaceConsumer {

        private final SampleOperations dependency;

        public InterfaceConsumer(SampleOperations dependency) {
            this.dependency = dependency;
        }

        public String invokeDependency() {
            return dependency.monitored("dependency");
        }
    }

    public static final class NoInterfaceService {

        @Monitored
        public void execute() {
        }
    }

    public static final class PlainObject {

        public String value() {
            return "plain";
        }
    }
}
