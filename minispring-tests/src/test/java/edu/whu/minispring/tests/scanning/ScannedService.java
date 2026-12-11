package edu.whu.minispring.tests.scanning;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.core.annotation.Destroy;
import edu.whu.minispring.core.annotation.Init;
import edu.whu.minispring.core.annotation.Monitored;

@Component
public final class ScannedService implements ScannedOperations {

    private static int initializationCount;
    private static int destructionCount;

    private final ScannedRepository repository;

    public ScannedService(ScannedRepository repository) {
        this.repository = repository;
    }

    @Init
    public void initialize() {
        initializationCount++;
    }

    @Override
    @Monitored
    public String monitoredValue() {
        return repository.value();
    }

    @Override
    public String plainValue() {
        return repository.value();
    }

    @Destroy
    public void destroy() {
        destructionCount++;
    }

    public static void resetLifecycleCounts() {
        initializationCount = 0;
        destructionCount = 0;
    }

    public static int initializationCount() {
        return initializationCount;
    }

    public static int destructionCount() {
        return destructionCount;
    }
}
