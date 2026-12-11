package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.scope.ScopeType;

record BeanDefinition(String name, Class<?> beanClass, ScopeType scope) {
}
