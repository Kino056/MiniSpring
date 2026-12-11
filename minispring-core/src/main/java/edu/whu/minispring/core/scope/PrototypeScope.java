package edu.whu.minispring.core.scope;

import java.util.function.Supplier;

public final class PrototypeScope<T> implements Scope<T> {

    @Override
    public T get(String name, Supplier<T> creator) {
        return creator.get();
    }
}
