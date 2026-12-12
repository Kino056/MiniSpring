package edu.whu.minispring.library.event;

import edu.whu.minispring.core.annotation.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Synchronous in-memory event publisher. Listeners are bound once by the demo
 * assembly entry before the first borrow; no framework-level event bus is used.
 */
@Component
public final class BorrowEventPublisher {

    private final List<BorrowListener> listeners = new ArrayList<>();

    public void addListener(BorrowListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener must not be null"));
    }

    public void publish(BorrowSucceededEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        for (BorrowListener listener : List.copyOf(listeners)) {
            listener.onBorrowSucceeded(event);
        }
    }

    public int listenerCount() {
        return listeners.size();
    }
}
