package io.github.k8s.watcher.spring.listener;

import io.fabric8.kubernetes.api.model.HasMetadata;
import io.github.k8s.watcher.core.K8sWatcher;
import io.github.k8s.watcher.core.event.ResourceEvent;
import io.github.k8s.watcher.core.listener.ResourceEventListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class K8sResourceListener implements SmartLifecycle, ResourceEventListener {
    
    @Autowired
    private K8sWatcher k8sWatcher;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    private final List<ResourceEventListener> eventListeners;
    
    private boolean running = false;
    
    public K8sResourceListener() {
        this.eventListeners = List.of(this);
    }
    
    @Override
    public void start() {
        if (!running) {
            k8sWatcher.start();
            k8sWatcher.addListener(this);
            running = true;
        }
    }
    
    @Override
    public void stop() {
        if (running) {
            k8sWatcher.removeListener(this);
            k8sWatcher.close();
            running = false;
        }
    }
    
    @Override
    public boolean isRunning() {
        return running;
    }
    
    @Override
    public boolean isAutoStartup() {
        return true;
    }
    
    @Override
    public void stop(Runnable callback) {
        stop();
        callback.run();
    }
    
    @Override
    public int getPhase() {
        return 0;
    }
    
    @Override
    public void onEvent(ResourceEvent event) {
        applicationContext.getBeansOfType(ResourceEventListener.class)
            .values()
            .forEach(listener -> {
                if (listener != this) {
                    try {
                        listener.onEvent(event);
                    } catch (Exception e) {
                        System.err.println("Error in event listener: " + e.getMessage());
                    }
                }
            });
    }
}