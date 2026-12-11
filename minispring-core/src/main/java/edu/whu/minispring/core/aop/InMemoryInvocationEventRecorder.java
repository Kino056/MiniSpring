package edu.whu.minispring.core.aop;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Single-threaded in-memory event recorder intended for demos and verification.
 */
public final class InMemoryInvocationEventRecorder implements InvocationEventRecorder {

    private final List<InvocationEvent> events = new ArrayList<>();

    @Override
    public void record(InvocationEvent event) {
        events.add(Objects.requireNonNull(event, "event must not be null"));
    }

    public List<InvocationEvent> snapshot() {
        return List.copyOf(events);
    }

    public void clear() {
        events.clear();
    }
}

