package edu.whu.minispring.core.factory;

record BeanInstance(Object target, Object exposedObject, LifecycleCallbacks callbacks) {

    void destroy() {
        callbacks.destroy(target);
    }
}
