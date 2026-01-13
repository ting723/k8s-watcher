package io.github.k8s.watcher.spring.config;

import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import io.github.k8s.watcher.core.K8sWatcher;
import io.github.k8s.watcher.core.config.WatcherConfig;
import io.github.k8s.watcher.spring.properties.K8sWatcherProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "k8s.watcher", name = "enabled", havingValue = "true", matchIfMissing = true)
public class K8sWatcherBeanConfiguration {
    
    @Bean
    @ConditionalOnMissingBean
    public KubernetesClient kubernetesClient() {
        return new KubernetesClientBuilder().build();
    }
    
    @Bean
    @ConditionalOnMissingBean
    public WatcherConfig watcherConfig(KubernetesClient kubernetesClient, K8sWatcherProperties properties) {
        WatcherConfig config = new WatcherConfig(kubernetesClient);
        
        config.setEnableLeaderElection(properties.getLeaderElection().isEnabled());
        
        if (properties.getLeaderElection().getNamespace() != null) {
            config.setLeaderElectionNamespace(properties.getLeaderElection().getNamespace());
        }
        
        config.setLeaderElectionName(properties.getLeaderElection().getName());
        config.setLeaderElectionLeaseDuration(properties.getLeaderElection().getLeaseDuration());
        config.setLeaderElectionRenewDeadline(properties.getLeaderElection().getRenewDeadline());
        config.setLeaderElectionRetryPeriod(properties.getLeaderElection().getRetryPeriod());
        
        config.setResyncIntervalSeconds(properties.getResyncIntervalSeconds());
        
        if (!properties.getWatchedNamespaces().isEmpty()) {
            properties.getWatchedNamespaces().forEach(config::addWatchedNamespace);
        }
        
        config.setWatchAllNamespaces(properties.isWatchAllNamespaces());
        config.setWorkerThreads(properties.getWorkerThreads());
        config.setEventQueueSize(properties.getEventQueueSize());
        config.setEnableMetrics(properties.isEnableMetrics());
        
        return config;
    }
    
    @Bean
    @ConditionalOnMissingBean
    public K8sWatcher k8sWatcher(WatcherConfig config) {
        return new K8sWatcher(config);
    }
}