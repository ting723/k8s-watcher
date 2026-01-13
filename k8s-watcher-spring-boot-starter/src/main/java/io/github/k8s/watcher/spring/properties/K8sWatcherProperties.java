package io.github.k8s.watcher.spring.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

@ConfigurationProperties(prefix = "k8s.watcher")
public class K8sWatcherProperties {
    
    private boolean enabled = true;
    
    private LeaderElection leaderElection = new LeaderElection();
    
    private int resyncIntervalSeconds = 600;
    
    private Set<String> watchedNamespaces = new HashSet<>();
    
    private boolean watchAllNamespaces = true;
    
    private int workerThreads = Runtime.getRuntime().availableProcessors();
    
    private int eventQueueSize = 10000;
    
    private boolean enableMetrics = false;
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public LeaderElection getLeaderElection() {
        return leaderElection;
    }
    
    public void setLeaderElection(LeaderElection leaderElection) {
        this.leaderElection = leaderElection;
    }
    
    public int getResyncIntervalSeconds() {
        return resyncIntervalSeconds;
    }
    
    public void setResyncIntervalSeconds(int resyncIntervalSeconds) {
        this.resyncIntervalSeconds = resyncIntervalSeconds;
    }
    
    public Set<String> getWatchedNamespaces() {
        return watchedNamespaces;
    }
    
    public void setWatchedNamespaces(Set<String> watchedNamespaces) {
        this.watchedNamespaces = watchedNamespaces;
    }
    
    public boolean isWatchAllNamespaces() {
        return watchAllNamespaces;
    }
    
    public void setWatchAllNamespaces(boolean watchAllNamespaces) {
        this.watchAllNamespaces = watchAllNamespaces;
    }
    
    public int getWorkerThreads() {
        return workerThreads;
    }
    
    public void setWorkerThreads(int workerThreads) {
        this.workerThreads = workerThreads;
    }
    
    public int getEventQueueSize() {
        return eventQueueSize;
    }
    
    public void setEventQueueSize(int eventQueueSize) {
        this.eventQueueSize = eventQueueSize;
    }
    
    public boolean isEnableMetrics() {
        return enableMetrics;
    }
    
    public void setEnableMetrics(boolean enableMetrics) {
        this.enableMetrics = enableMetrics;
    }
    
    public static class LeaderElection {
        
        private boolean enabled = true;
        
        private String namespace;
        
        private String name = "k8s-watcher";
        
        private Duration leaseDuration = Duration.ofSeconds(15);
        
        private Duration renewDeadline = Duration.ofSeconds(10);
        
        private Duration retryPeriod = Duration.ofSeconds(2);
        
        public boolean isEnabled() {
            return enabled;
        }
        
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
        
        public String getNamespace() {
            return namespace;
        }
        
        public void setNamespace(String namespace) {
            this.namespace = namespace;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
        
        public Duration getLeaseDuration() {
            return leaseDuration;
        }
        
        public void setLeaseDuration(Duration leaseDuration) {
            this.leaseDuration = leaseDuration;
        }
        
        public Duration getRenewDeadline() {
            return renewDeadline;
        }
        
        public void setRenewDeadline(Duration renewDeadline) {
            this.renewDeadline = renewDeadline;
        }
        
        public Duration getRetryPeriod() {
            return retryPeriod;
        }
        
        public void setRetryPeriod(Duration retryPeriod) {
            this.retryPeriod = retryPeriod;
        }
    }
}