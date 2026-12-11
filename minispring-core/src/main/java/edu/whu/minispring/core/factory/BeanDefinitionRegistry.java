package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.scope.ScopeType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class BeanDefinitionRegistry {

    private final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();

    void register(String name, Class<?> beanClass, ScopeType scope) {
        if (Objects.requireNonNull(name, "Bean name must not be null").isBlank()) {
            throw new IllegalArgumentException("Bean name must not be blank");
        }
        BeanDefinition definition = new BeanDefinition(
                name, Objects.requireNonNull(beanClass, "Bean class must not be null"),
                Objects.requireNonNull(scope, "Bean scope must not be null"));
        if (definitions.putIfAbsent(name, definition) != null) {
            throw new IllegalArgumentException("Bean name already registered: " + name);
        }
    }

    BeanDefinition byName(String name) {
        BeanDefinition definition = definitions.get(name);
        if (definition == null) {
            throw new IllegalStateException("No bean named '" + name + "'");
        }
        return definition;
    }

    BeanDefinition byType(Class<?> type) {
        Objects.requireNonNull(type, "Bean type must not be null");
        List<BeanDefinition> matches = definitions.values().stream()
                .filter(definition -> type.isAssignableFrom(definition.beanClass()))
                .toList();
        if (matches.isEmpty()) {
            throw new IllegalStateException("No bean of type " + type.getName());
        }
        if (matches.size() > 1) {
            throw new IllegalStateException("Multiple beans of type " + type.getName() + ": "
                    + matches.stream().map(BeanDefinition::name).toList());
        }
        return matches.getFirst();
    }

    void clear() {
        definitions.clear();
    }
}
