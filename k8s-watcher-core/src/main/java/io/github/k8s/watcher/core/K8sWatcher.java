mvnd compile -epackage io.github.k8s.watcher.core;

import io.fabric8.kubernetes.api.model.HasMetadata;
import io.github.k8s.watcher.core.config.WatcherConfig;
import io.github.k8s.watcher.core.event.ResourceEvent;
import io.github.k8s.watcher.core.leader.LeaderElection;
import io.github.k8s.watcher.core.leader.LeaderElectionListener;
import io.github.k8s.watcher.core.listener.ResourceEventListener;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
public class K8sWatcher implements AutoCloseable {
    
    private final WatcherConfig config;
    
    private final List<ResourceEventListener> listeners = new CopyOnWriteArrayList<>();
    
    private final Map<String, ResourceWatcher<?>> activeWatchers = new ConcurrentHashMap<>();
    
    private final ExecutorService eventExecutor;
    
    private final BlockingQueue<ResourceEvent> eventQueue;
    
    private final AtomicBoolean running = new AtomicBoolean(false);
    
    private LeaderElection leaderElection;
    
    private final AtomicBoolean isLeader = new AtomicBoolean(false);
    
    public K8sWatcher() {
        this(new WatcherConfig());
    }
    
    public K8sWatcher(WatcherConfig config) {
        this.config = Objects.requireNonNull(config, "config cannot be null");
        this.eventQueue = new LinkedBlockingQueue<>(config.getEventQueueSize());
        this.eventExecutor = Executors.newFixedThreadPool(config.getWorkerThreads(), 
            r -> {
                Thread t = new Thread(r, "k8s-watcher-event-" + System.currentTimeMillis());
                t.setDaemon(true);
                return t;
            });
    }
    
    public void start() {
        if (running.compareAndSet(false, true)) {
            log.info("Starting K8sWatcher...");
            
            if (config.isEnableLeaderElection()) {
                startLeaderElection();
            } else {
                isLeader.set(true);
                startWatching();
            }
            
            startEventProcessor();
            log.info("K8sWatcher started successfully");
        }
    }
    
    private void startLeaderElection() {
        String namespace = config.getLeaderElectionNamespace() != null 
            ? config.getLeaderElectionNamespace() 
            : config.getKubernetesClient().getNamespace();
        
        leaderElection = new LeaderElection(
            config.getKubernetesClient(),
            namespace,
            config.getLeaderElectionName(),
            config.getLeaderElectionLeaseDuration(),
            config.getLeaderElectionRenewDeadline(),
            config.getLeaderElectionRetryPeriod(),
            new LeaderElectionListener() {
                @Override
                public void onGainedLeadership() {
                    log.info("Gained leadership, starting to watch resources");
                    isLeader.set(true);
                    startWatching();
                }
                
                @Override
                public void onLostLeadership() {
                    log.warn("Lost leadership, stopping resource watching");
                    isLeader.set(false);
                    stopWatching();
                }
            }
        );
        
        leaderElection.start();
    }
    
    private void startWatching() {
        log.info("Starting to watch resources");
    }
    
    private void stopWatching() {
        log.info("Stopping resource watching");
        activeWatchers.values().forEach(ResourceWatcher::close);
        activeWatchers.clear();
    }
    
    private void startEventProcessor() {
        for (int i = 0; i < config.getWorkerThreads(); i++) {
            eventExecutor.submit(() -> {
                while (running.get() || !eventQueue.isEmpty()) {
                    try {
                        ResourceEvent event = eventQueue.poll(1, TimeUnit.SECONDS);
                        if (event != null) {
                            processEvent(event);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (Exception e) {
                        log.error("Error processing event", e);
                    }
                }
            });
        }
    }
    
    private void processEvent(ResourceEvent event) {
        for (ResourceEventListener listener : listeners) {
            try {
                listener.onEvent(event);
            } catch (Exception e) {
                log.error("Error in event listener", e);
            }
        }
    }
    
    public <T extends HasMetadata> void watch(Class<T> resourceType) {
        watch(resourceType, null);
    }
    
    public <T extends HasMetadata> void watch(Class<T> resourceType, String namespace) {
        if (!isLeader.get()) {
            log.debug("Not leader, skipping watch registration for {}", resourceType.getSimpleName());
            return;
        }
        
        String key = getWatcherKey(resourceType, namespace);
        
        if (activeWatchers.containsKey(key)) {
            log.debug("Watcher already exists for {}", key);
            return;
        }
        
        log.info("Registering watcher for {}", key);
        
        ResourceWatcher<T> watcher = new ResourceWatcher<>(
            config.getKubernetesClient(),
            resourceType,
            namespace,
            config.getResyncIntervalSeconds(),
            this::publishEvent
        );
        
        activeWatchers.put(key, watcher);
        watcher.start();
    }
    
    public <T extends HasMetadata> void unwatch(Class<T> resourceType) {
        unwatch(resourceType, null);
    }
    
    public <T extends HasMetadata> void unwatch(Class<T> resourceType, String namespace) {
        String key = getWatcherKey(resourceType, namespace);
        ResourceWatcher<?> watcher = activeWatchers.remove(key);
        if (watcher != null) {
            log.info("Unregistering watcher for {}", key);
            watcher.close();
        }
    }
    
    private <T extends HasMetadata> String getWatcherKey(Class<T> resourceType, String namespace) {
        return namespace != null 
            ? resourceType.getSimpleName() + ":" + namespace 
            : resourceType.getSimpleName();
    }
    
    private void publishEvent(ResourceEvent event) {
        if (!eventQueue.offer(event)) {
            log.warn("Event queue is full, dropping event: {}", event);
        }
    }
    
    public void addListener(ResourceEventListener listener) {
        Objects.requireNonNull(listener, "listener cannot be null");
        listeners.add(listener);
    }
    
    public void removeListener(ResourceEventListener listener) {
        listeners.remove(listener);
    }
    
    public boolean isRunning() {
        return running.get();
    }
    
    public boolean isLeader() {
        return isLeader.get();
    }
    
    @Override
    public void close() {
        if (running.compareAndSet(true, false)) {
            log.info("Closing K8sWatcher...");
            
            if (leaderElection != null) {
                leaderElection.close();
            }
            
            stopWatching();
            
            eventExecutor.shutdown();
            try {
                if (!eventExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                    eventExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                eventExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
            
            log.info("K8sWatcher closed");
        }
    }
}