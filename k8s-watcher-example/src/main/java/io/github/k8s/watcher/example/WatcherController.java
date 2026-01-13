package io.github.k8s.watcher.example;

import io.fabric8.kubernetes.api.model.*;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.github.k8s.watcher.core.K8sWatcher;
import io.github.k8s.watcher.core.event.*;
import io.github.k8s.watcher.core.listener.ResourceEventListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api")
public class WatcherController {
    
    @Autowired
    private K8sWatcher k8sWatcher;
    
    private final AtomicLong eventCount = new AtomicLong(0);
    
    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("running", k8sWatcher.isRunning());
        status.put("leader", k8sWatcher.isLeader());
        status.put("eventCount", eventCount.get());
        return status;
    }
    
    @GetMapping("/watch/pods")
    public String watchPods() {
        k8sWatcher.watch(Pod.class);
        return "Started watching Pods";
    }
    
    @GetMapping("/watch/deployments")
    public String watchDeployments() {
        k8sWatcher.watch(Deployment.class);
        return "Started watching Deployments";
    }
    
    @GetMapping("/watch/services")
    public String watchServices() {
        k8sWatcher.watch(Service.class);
        return "Started watching Services";
    }
    
    @Bean
    public ResourceEventListener exampleEventListener() {
        return new ResourceEventListener() {
            @Override
            public void onEvent(ResourceEvent event) {
                eventCount.incrementAndGet();
                
                String message = String.format("[%s] %s %s/%s", 
                    event.getClass().getSimpleName(),
                    event.getResourceType(),
                    event.getNamespace(),
                    event.getName());
                
                System.out.println(message);
                
                if (event instanceof ResourceAddedEvent) {
                    handleAdded((ResourceAddedEvent) event);
                } else if (event instanceof ResourceModifiedEvent) {
                    handleModified((ResourceModifiedEvent) event);
                } else if (event instanceof ResourceDeletedEvent) {
                    handleDeleted((ResourceDeletedEvent) event);
                }
            }
            
            private void handleAdded(ResourceAddedEvent event) {
                System.out.println("Resource added: " + event.getResource());
            }
            
            private void handleModified(ResourceModifiedEvent event) {
                System.out.println("Resource modified: " + event.getResource());
            }
            
            private void handleDeleted(ResourceDeletedEvent event) {
                System.out.println("Resource deleted: " + event.getResource());
            }
        };
    }
}