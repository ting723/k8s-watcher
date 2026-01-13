package io.github.k8s.watcher.core;

import io.fabric8.kubernetes.api.model.HasMetadata;
import io.fabric8.kubernetes.api.model.KubernetesResourceList;
import io.fabric8.kubernetes.client.*;
import io.fabric8.kubernetes.client.dsl.MixedOperation;
import io.fabric8.kubernetes.client.dsl.Resource;
import io.github.k8s.watcher.core.event.*;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.function.Consumer;

@Slf4j
public class ResourceWatcher<T extends HasMetadata> implements AutoCloseable {
    
    private final KubernetesClient client;
    
    private final Class<T> resourceType;
    
    private final String namespace;
    
    private final int resyncIntervalSeconds;
    
    private final Consumer<ResourceEvent> eventPublisher;
    
    private final ScheduledExecutorService scheduler;
    
    private Watch watch;
    
    private final AtomicBoolean running = new AtomicBoolean(false);
    
    public ResourceWatcher(KubernetesClient client, Class<T> resourceType, String namespace, 
                          int resyncIntervalSeconds, Consumer<ResourceEvent> eventPublisher) {
        this.client = Objects.requireNonNull(client, "client cannot be null");
        this.resourceType = Objects.requireNonNull(resourceType, "resourceType cannot be null");
        this.namespace = namespace;
        this.resyncIntervalSeconds = resyncIntervalSeconds;
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher cannot be null");
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "k8s-watcher-" + resourceType.getSimpleName());
            t.setDaemon(true);
            return t;
        });
    }
    
    public void start() {
        if (running.compareAndSet(false, true)) {
            log.debug("Starting watcher for {} in namespace {}", resourceType.getSimpleName(), namespace);
            
            try {
                startWatching();
                
                scheduler.scheduleAtFixedRate(
                    this::resync,
                    resyncIntervalSeconds,
                    resyncIntervalSeconds,
                    TimeUnit.SECONDS
                );
                
                log.debug("Watcher started for {} in namespace {}", resourceType.getSimpleName(), namespace);
            } catch (Exception e) {
                log.error("Failed to start watcher for {}", resourceType.getSimpleName(), e);
                running.set(false);
                throw e;
            }
        }
    }
    
    private void startWatching() {
        MixedOperation<T, KubernetesResourceList<T>, Resource<T>> operation = client.resources(resourceType);
        
        if (namespace != null) {
            operation = operation.inNamespace(namespace);
        }
        
        watch = operation.watch(new Watcher<>() {
            @Override
            public void eventReceived(Action action, T resource) {
                handleEvent(action, resource);
            }
            
            @Override
            public void onClose(WatcherException cause) {
                if (cause != null) {
                    log.warn("Watcher closed for {} in namespace {}: {}", 
                        resourceType.getSimpleName(), namespace, cause.getMessage());
                    if (running.get()) {
                        log.info("Attempting to restart watcher for {}", resourceType.getSimpleName());
                        scheduleRestart();
                    }
                } else {
                    log.info("Watcher closed normally for {} in namespace {}", 
                        resourceType.getSimpleName(), namespace);
                }
            }
        });
    }
    
    private void handleEvent(Action action, T resource) {
        String resourceType = resource.getKind();
        String namespace = resource.getMetadata().getNamespace();
        String name = resource.getMetadata().getName();
        
        ResourceEvent event = switch (action) {
            case ADDED -> new ResourceAddedEvent(resource, resourceType, namespace, name);
            case MODIFIED -> new ResourceModifiedEvent(resource, resourceType, namespace, name, null);
            case DELETED -> new ResourceDeletedEvent(resource, resourceType, namespace, name);
            case ERROR -> {
                log.error("Error event received for {}/{}", resourceType, name);
                yield null;
            }
        };
        
        if (event != null) {
            eventPublisher.accept(event);
        }
    }
    
    private void resync() {
        if (!running.get()) {
            return;
        }
        
        log.debug("Resyncing watcher for {} in namespace {}", resourceType.getSimpleName(), namespace);
        
        try {
            MixedOperation<T, KubernetesResourceList<T>, Resource<T>> operation = client.resources(resourceType);
            
            if (namespace != null) {
                operation = operation.inNamespace(namespace);
            }
            
            operation.list().getItems().forEach(resource -> {
                eventPublisher.accept(new ResourceAddedEvent(
                    resource,
                    resource.getKind(),
                    resource.getMetadata().getNamespace(),
                    resource.getMetadata().getName()
                ));
            });
            
            log.debug("Resync completed for {} in namespace {}", resourceType.getSimpleName(), namespace);
        } catch (Exception e) {
            log.error("Error during resync for {}", resourceType.getSimpleName(), e);
        }
    }
    
    private void scheduleRestart() {
        scheduler.schedule(() -> {
            if (running.get()) {
                try {
                    startWatching();
                } catch (Exception e) {
                    log.error("Failed to restart watcher for {}", resourceType.getSimpleName(), e);
                }
            }
        }, 5, TimeUnit.SECONDS);
    }
    
    @Override
    public void close() {
        if (running.compareAndSet(true, false)) {
            log.debug("Closing watcher for {} in namespace {}", resourceType.getSimpleName(), namespace);
            
            if (watch != null) {
                watch.close();
            }
            
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            
            log.debug("Watcher closed for {} in namespace {}", resourceType.getSimpleName(), namespace);
        }
    }
}