package io.github.k8s.watcher.core.listener;

import io.github.k8s.watcher.core.event.ResourceEvent;

@FunctionalInterface
public interface ResourceEventListener {
    
    void onEvent(ResourceEvent event);
}