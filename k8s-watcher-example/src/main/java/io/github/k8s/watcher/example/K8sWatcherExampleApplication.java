package io.github.k8s.watcher.example;

import io.fabric8.kubernetes.api.model.Pod;
import io.github.k8s.watcher.core.event.ResourceEvent;
import io.github.k8s.watcher.core.listener.ResourceEventListener;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class K8sWatcherExampleApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(K8sWatcherExampleApplication.class, args);
    }
    
    @Bean
    public ResourceEventListener podEventListener() {
        return new ResourceEventListener() {
            @Override
            public void onEvent(ResourceEvent event) {
                if ("Pod".equals(event.getResourceType())) {
                    System.out.println("Pod Event: " + event.getClass().getSimpleName() + 
                        " - " + event.getNamespace() + "/" + event.getName());
                }
            }
        };
    }
}