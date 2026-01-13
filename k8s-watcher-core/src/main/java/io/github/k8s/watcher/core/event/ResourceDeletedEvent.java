package io.github.k8s.watcher.core.event;

import io.fabric8.kubernetes.api.model.HasMetadata;

public record ResourceDeletedEvent(HasMetadata resource, String resourceType, String namespace, String name) implements ResourceEvent {
    @Override
    public HasMetadata getResource() {
        return resource;
    }
    
    @Override
    public String getResourceType() {
        return resourceType;
    }
    
    @Override
    public String getNamespace() {
        return namespace;
    }
    
    @Override
    public String getName() {
        return name;
    }
}