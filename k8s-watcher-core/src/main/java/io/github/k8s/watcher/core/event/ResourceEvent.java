package io.github.k8s.watcher.core.event;

import io.fabric8.kubernetes.api.model.HasMetadata;

sealed public interface ResourceEvent permits ResourceAddedEvent, ResourceModifiedEvent, ResourceDeletedEvent {
    
    HasMetadata getResource();
    
    String getResourceType();
    
    String getNamespace();
    
    String getName();
}