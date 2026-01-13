package io.github.k8s.watcher.core.event;

import io.fabric8.kubernetes.api.model.HasMetadata;

public record ResourceModifiedEvent(HasMetadata resource, String resourceType, String namespace, String name, HasMetadata oldResource) implements ResourceEvent {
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