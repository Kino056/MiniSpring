package edu.whu.minispring.core.scope;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;

public final class SingletonScope<T> implements Scope<T> {

    private final LinkedHashMap<String, T> instances = new LinkedHashMap<>();

    @Override
    public T get(String name, Supplier<T> creator) {
        T instance = instances.get(name);
        if (instance == null) {
            // 创建期间可能递归取得其他单例，完整创建后再入缓存。
            instance = creator.get();
            instances.put(name, instance);
        }
        return instance;
    }

    public List<T> drainInReverseOrder() {
        List<T> result = List.copyOf(instances.sequencedValues().reversed());
        instances.clear();
        return result;
    }
}
