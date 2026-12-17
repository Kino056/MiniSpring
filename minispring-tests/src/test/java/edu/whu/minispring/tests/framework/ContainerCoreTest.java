package edu.whu.minispring.tests.framework;

import edu.whu.minispring.core.MiniApplicationContext;
import edu.whu.minispring.core.annotation.Destroy;
import edu.whu.minispring.core.annotation.Init;
import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.annotation.Qualifier;
import edu.whu.minispring.core.aop.AopConfigurationException;
import edu.whu.minispring.core.aop.InvocationEvent;
import edu.whu.minispring.core.factory.BeanAccessStats;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static edu.whu.minispring.core.scope.ScopeType.PROTOTYPE;
import static edu.whu.minispring.core.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerCoreTest {

    @Test
    void reusesSingleInstanceAndInitializesItOnFirstLookup() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("dependency", Dependency.class, SINGLETON);
            context.register("service", Service.class, SINGLETON);
            context.start();

            Trace trace = context.getBean(Trace.class);
            assertEquals(List.of(), trace.events);
            Service service = context.getBean(Service.class);
            assertSame(service, context.getBean("service"));
            assertSame(context.getBean(Dependency.class), service.dependency);
            assertEquals(List.of("init dependency", "init service"), trace.events);
        }
    }

    @Test
    void createsAndInitializesEachPrototypeWithoutRetainingItForDestroy() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("dependency", Dependency.class, PROTOTYPE);
            context.start();

            Trace trace = context.getBean(Trace.class);
            assertNotSame(context.getBean(Dependency.class), context.getBean("dependency"));
            context.close();
            assertEquals(List.of("init dependency", "init dependency"), trace.events);
        }
    }

    @Test
    void rejectsAmbiguityAndSelectsQualifiedDependency() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("email", EmailSender.class, SINGLETON);
            context.register("campus", CampusSender.class, SINGLETON);
            context.register("ambiguous", UnqualifiedService.class, SINGLETON);
            context.register("qualified", QualifiedService.class, SINGLETON);
            context.start();

            IllegalStateException error = assertThrows(
                    IllegalStateException.class, () -> context.getBean(UnqualifiedService.class));
            assertTrue(error.getMessage().contains("[email, campus]"));
            assertSame(context.getBean("email"), context.getBean(QualifiedService.class).sender);
        }
    }

    @Test
    void reportsMissingBeanAndWrongQualifiedType() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("campus", Trace.class, SINGLETON);
            context.register("missing", QualifiedService.class, SINGLETON);
            context.register("wrong", WrongQualifiedService.class, SINGLETON);
            context.start();

            assertTrue(assertThrows(IllegalStateException.class, () -> context.getBean("missing"))
                    .getMessage().contains("No bean named 'email'"));
            assertTrue(assertThrows(IllegalStateException.class, () -> context.getBean("wrong"))
                    .getMessage().contains("Bean 'campus' is not assignable"));
        }
    }

    @Test
    void reportsCycleWithItsPathAndAllowsLaterLookups() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("left", Left.class, SINGLETON);
            context.register("right", Right.class, PROTOTYPE);
            context.register("trace", Trace.class, SINGLETON);
            context.start();

            for (int attempt = 0; attempt < 2; attempt++) {
                assertTrue(assertThrows(IllegalStateException.class, () -> context.getBean("left"))
                        .getMessage().contains("left -> right -> left"));
            }
            assertEquals(List.of(), context.getBean(Trace.class).events);
        }
    }

    @Test
    void continuesReverseDestructionAfterCallbackFailure() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("dependency", Dependency.class, SINGLETON);
            context.register("failing", FailingDestroy.class, SINGLETON);
            context.start();

            Trace trace = context.getBean(Trace.class);
            context.getBean("dependency");
            context.getBean("failing");
            IllegalStateException error = assertThrows(IllegalStateException.class, context::close);
            assertEquals("destroy failed", error.getCause().getMessage());
            context.close();
            assertEquals(List.of("init dependency", "destroy failing", "destroy dependency"), trace.events);
            assertThrows(IllegalStateException.class, () -> context.getBean("trace"));
        }
    }

    @Test
    void retriesSingletonAfterInitializationFailure() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("retrying", RetryingBean.class, SINGLETON);
            context.start();

            Trace trace = context.getBean(Trace.class);
            assertThrows(IllegalStateException.class, () -> context.getBean("retrying"));
            assertSame(context.getBean("retrying"), context.getBean("retrying"));
            context.close();
            assertEquals(List.of("init retry", "init retry", "destroy retry"), trace.events);
        }
    }

    @Test
    void enforcesRegistrationAndLookupStates() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("bean", Trace.class, SINGLETON);
            assertThrows(IllegalArgumentException.class, () -> context.register("bean", EmailSender.class, PROTOTYPE));
            assertThrows(IllegalStateException.class, () -> context.getBean("bean"));
            context.start();
            assertThrows(IllegalStateException.class, () -> context.register("other", Trace.class, SINGLETON));
            assertThrows(IllegalStateException.class, context::start);
            assertSame(context.getBean(Trace.class), context.getBean("bean"));
            context.close();
            assertThrows(IllegalStateException.class, () -> context.getBean("bean"));
            assertEquals(new BeanAccessStats(4, 2, 2), context.getBeanAccessStats());
        }
    }

    @Test
    void rejectsInvalidConstructorAndLifecycleMethod() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("constructors", MultipleConstructors.class, SINGLETON);
            context.register("callback", InvalidCallback.class, SINGLETON);
            context.start();

            assertTrue(assertThrows(IllegalStateException.class, () -> context.getBean("constructors"))
                    .getMessage().contains("exactly one public constructor"));
            assertTrue(assertThrows(IllegalStateException.class, () -> context.getBean("callback"))
                    .getMessage().contains("Lifecycle method must be public"));
        }
    }

    @Test
    void injectsExistingProxyAndOnlyCountsExternalLookups() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("monitored", MonitoredSender.class, SINGLETON);
            context.register("client", UnqualifiedService.class, SINGLETON);
            context.start();

            Sender sender = context.getBean(UnqualifiedService.class).sender;
            assertSame(sender, context.getBean(Sender.class));
            assertSame(sender, context.getBean("monitored"));
            assertEquals("ready", sender.send());
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"),
                    context.getInvocationEvents().stream().map(InvocationEvent::phase).toList());
            assertThrows(IllegalStateException.class, () -> context.getBean(MonitoredSender.class));
            assertEquals(new BeanAccessStats(4, 3, 1), context.getBeanAccessStats());

            Trace trace = context.getBean(Trace.class);
            context.close();
            assertEquals(List.of("init monitored", "destroy monitored"), trace.events);
        }
    }

    @Test
    void invokesBothInterfaceMethodsOnPackagePrivateBean() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("packageSender", PackageSender.class, SINGLETON);
            context.start();

            MessageOperations sender = context.getBean(MessageOperations.class);
            assertEquals("sent:venue", sender.send("venue"));
            assertEquals("ready", sender.status());
            assertEquals(List.of("send:venue", "status"), context.getBean(Trace.class).events);
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"),
                    context.getInvocationEvents().stream().map(InvocationEvent::phase).toList());
            assertTrue(context.getInvocationEvents().stream().allMatch(event -> event.methodName().equals("send")));
        }
    }

    @Test
    void rejectsMissingProxyInterfaceBeforeConstructingBean() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("noInterface", NoInterfaceBean.class, SINGLETON);
            context.start();

            Trace trace = context.getBean(Trace.class);
            AopConfigurationException error = assertThrows(
                    AopConfigurationException.class, () -> context.getBean("noInterface"));
            assertTrue(error.getMessage().contains("implements no interface"));
            assertEquals(List.of(), trace.events);
            context.close();
            assertEquals(List.of(), trace.events);
        }
    }

    @Test
    void cleansUpInitializedSingletonWhenJdkProxyCreationFails() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("trace", Trace.class, SINGLETON);
            context.register("sealedProxy", SealedProxyBean.class, SINGLETON);
            context.start();

            Trace trace = context.getBean(Trace.class);
            for (int attempt = 0; attempt < 2; attempt++) {
                AopConfigurationException error = assertThrows(
                        AopConfigurationException.class, () -> context.getBean("sealedProxy"));
                assertInstanceOf(IllegalArgumentException.class, error.getCause());
                assertEquals(1, error.getSuppressed().length);
                assertEquals("cleanup failed", error.getSuppressed()[0].getCause().getMessage());
            }
            List<String> expected = List.of("construct proxy", "init proxy", "destroy proxy",
                    "construct proxy", "init proxy", "destroy proxy");
            assertEquals(expected, trace.events);
            context.close();
            assertEquals(expected, trace.events);
        }
    }

    public interface MessageOperations {
        String send(String value);

        String status();
    }

    static final class PackageSender implements MessageOperations {
        private final Trace trace;

        public PackageSender(Trace trace) {
            this.trace = trace;
        }

        @Override
        @Monitored
        public String send(String value) {
            trace.events.add("send:" + value);
            return "sent:" + value;
        }

        @Override
        public String status() {
            trace.events.add("status");
            return "ready";
        }
    }

    public sealed interface SealedOperations permits SealedProxyBean {
        void execute();
    }

    public abstract static class ProxyLifecycleBean {
        private final Trace trace;

        protected ProxyLifecycleBean(Trace trace) {
            this.trace = trace;
            trace.events.add("construct proxy");
        }

        @Init
        public void init() {
            trace.events.add("init proxy");
        }

        @Monitored
        public void execute() {
        }

        @Destroy
        public void destroy() {
            trace.events.add("destroy proxy");
            throw new IllegalStateException("cleanup failed");
        }
    }

    public static final class NoInterfaceBean extends ProxyLifecycleBean {
        public NoInterfaceBean(Trace trace) {
            super(trace);
        }
    }

    public static final class SealedProxyBean extends ProxyLifecycleBean implements SealedOperations {
        public SealedProxyBean(Trace trace) {
            super(trace);
        }
    }

    public static final class Trace {
        final List<String> events = new ArrayList<>();
    }

    public static final class Dependency {
        private final Trace trace;

        public Dependency(Trace trace) {
            this.trace = trace;
        }

        @Init
        public void init() {
            trace.events.add("init dependency");
        }

        @Destroy
        public void destroy() {
            trace.events.add("destroy dependency");
        }
    }

    public static final class Service {
        private final Dependency dependency;
        private final Trace trace;

        public Service(Dependency dependency, Trace trace) {
            this.dependency = dependency;
            this.trace = trace;
        }

        @Init
        public void init() {
            trace.events.add("init service");
        }
    }

    public interface Sender {
        String send();
    }

    public static final class EmailSender implements Sender {
        @Override
        public String send() {
            return "email";
        }
    }

    public static final class CampusSender implements Sender {
        @Override
        public String send() {
            return "campus";
        }
    }

    public static final class UnqualifiedService {
        private final Sender sender;

        public UnqualifiedService(Sender sender) {
            this.sender = sender;
        }
    }

    public static final class QualifiedService {
        private final Sender sender;

        public QualifiedService(@Qualifier("email") Sender sender) {
            this.sender = sender;
        }
    }

    public static final class WrongQualifiedService {
        public WrongQualifiedService(@Qualifier("campus") Sender sender) {
        }
    }

    public static final class Left {
        public Left(Right right) {
        }
    }

    public static final class Right {
        public Right(Left left) {
        }
    }

    public static final class FailingDestroy {
        private final Trace trace;

        public FailingDestroy(Trace trace) {
            this.trace = trace;
        }

        @Destroy
        public void destroy() {
            trace.events.add("destroy failing");
            throw new IllegalStateException("destroy failed");
        }
    }

    public static final class RetryingBean {
        private final Trace trace;

        public RetryingBean(Trace trace) {
            this.trace = trace;
        }

        @Init
        public void init() {
            trace.events.add("init retry");
            if (trace.events.size() == 1) {
                throw new IllegalStateException("try again");
            }
        }

        @Destroy
        public void destroy() {
            trace.events.add("destroy retry");
        }
    }

    public static final class MultipleConstructors {
        public MultipleConstructors() {
        }

        public MultipleConstructors(Trace trace) {
        }
    }

    public static final class InvalidCallback {
        @Init
        private void init() {
        }
    }

    public static final class MonitoredSender implements Sender {
        private final Trace trace;

        public MonitoredSender(Trace trace) {
            this.trace = trace;
        }

        @Init
        public void init() {
            trace.events.add("init monitored");
        }

        @Override
        @Monitored
        public String send() {
            return trace.events.contains("init monitored") ? "ready" : "uninitialized";
        }

        @Destroy
        public void destroy() {
            trace.events.add("destroy monitored");
        }
    }
}
