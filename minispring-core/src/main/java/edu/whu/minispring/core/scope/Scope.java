package edu.whu.minispring.core.scope;

import java.util.function.Supplier;

public interface Scope<T> {
    T get(String name, Supplier<T> creator);
}
