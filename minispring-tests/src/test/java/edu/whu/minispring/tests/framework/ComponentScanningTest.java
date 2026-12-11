package edu.whu.minispring.tests.framework;

import edu.whu.minispring.core.MiniApplicationContext;
import edu.whu.minispring.core.aop.InvocationEvent;
import edu.whu.minispring.core.factory.BeanAccessStats;
import edu.whu.minispring.core.scope.ScopeType;
import edu.whu.minispring.tests.scanning.ScannedOperations;
import edu.whu.minispring.tests.scanning.ScannedRepository;
import edu.whu.minispring.tests.scanning.ScannedService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentScanningTest {

    private static final String SCAN_PACKAGE = "edu.whu.minispring.tests.scanning";

    @Test
    @DisplayName("Scanning registers singleton components and reuses DI, lifecycle, AOP, and metrics")
    void scannedComponentsUseTheExistingContainerPipeline() {
        ScannedService.resetLifecycleCounts();

        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.scan(SCAN_PACKAGE);
            context.start();

            ScannedOperations service = context.getBean(ScannedOperations.class);
            assertSame(service, context.getBean("scannedService"));
            assertTrue(Proxy.isProxyClass(service.getClass()));
            assertEquals("scanned-ready", service.monitoredValue());
            assertEquals("scanned-ready", service.plainValue());
            assertEquals(1, ScannedService.initializationCount());
            assertEquals(
                    List.of("log-enter", "timer-start", "timer-end", "log-exit"),
                    phases(context));
            assertEquals(new BeanAccessStats(2, 2, 0), context.getBeanAccessStats());
        }

        assertEquals(1, ScannedService.destructionCount());
    }

    @Test
    @DisplayName("Scanning and explicit registration have equivalent lifecycle and proxy behavior")
    void scanningMatchesExplicitRegistration() {
        RunResult scanned = runContext(true);
        RunResult explicit = runContext(false);

        assertEquals(explicit, scanned);
    }

    @Test
    @DisplayName("Scanning is limited to NEW state and keeps normal duplicate-name validation")
    void scanningHonorsRegistrationRules() {
        try (MiniApplicationContext running = new MiniApplicationContext()) {
            running.start();
            assertThrows(IllegalStateException.class, () -> running.scan(SCAN_PACKAGE));
        }

        try (MiniApplicationContext duplicate = new MiniApplicationContext()) {
            duplicate.register("scannedRepository", ScannedRepository.class, ScopeType.SINGLETON);
            IllegalArgumentException error = assertThrows(
                    IllegalArgumentException.class,
                    () -> duplicate.scan(SCAN_PACKAGE));
            assertTrue(error.getMessage().contains("scannedRepository"));
        }
    }

    @Test
    @DisplayName("Scanning rejects blank package names")
    void scanningRejectsBlankPackageName() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            assertThrows(IllegalArgumentException.class, () -> context.scan("  "));
        }
    }

    private static RunResult runContext(boolean scan) {
        ScannedService.resetLifecycleCounts();
        List<String> phases;
        String value;
        boolean proxied;
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            if (scan) {
                context.scan(SCAN_PACKAGE);
            } else {
                context.register("scannedRepository", ScannedRepository.class, ScopeType.SINGLETON);
                context.register("scannedService", ScannedService.class, ScopeType.SINGLETON);
            }
            context.start();
            ScannedOperations service = context.getBean(ScannedOperations.class);
            value = service.monitoredValue();
            phases = phases(context);
            proxied = Proxy.isProxyClass(service.getClass());
            assertEquals(1, ScannedService.initializationCount());
        }
        return new RunResult(
                value,
                phases,
                proxied,
                ScannedService.initializationCount(),
                ScannedService.destructionCount());
    }

    private static List<String> phases(MiniApplicationContext context) {
        return context.getInvocationEvents().stream().map(InvocationEvent::phase).toList();
    }

    private record RunResult(
            String value,
            List<String> phases,
            boolean proxied,
            int initializationCount,
            int destructionCount) {
    }
}
