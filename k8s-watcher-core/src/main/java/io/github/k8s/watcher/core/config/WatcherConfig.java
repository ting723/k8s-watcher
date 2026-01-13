package io.github.k8s.watcher.core.config;

import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public class WatcherConfig {
    
    private KubernetesClient kubernetesClient;
    
    private Config kubernetesConfig;
    
    private boolean enableLeaderElection = true;
    
    private String leaderElectionNamespace;
    
    private String leaderElectionName = "k8s-watcher";
    
    private Duration leaderElectionLeaseDuration = Duration.ofSeconds(15);
    
    private Duration leaderElectionRenewDeadline = Duration.ofSeconds(10);
    
    private Duration leaderElectionRetryPeriod = Duration.ofSeconds(2);
    
    private int resyncIntervalSeconds = 600;
    
    private Set<String> watchedNamespaces = new CopyOnWriteArraySet<>();
    
    private boolean watchAllNamespaces = true;
    
    private int workerThreads = Runtime.getRuntime().availableProcessors();
    
    private int eventQueueSize = 10000;
    
    private boolean enableMetrics = false;
    
    public WatcherConfig() {
        this.kubernetesConfig = Config.autoConfigure(null);
        this.kubernetesClient = new KubernetesClientBuilder().withConfig(this.kubernetesConfig).build();
    }
    
    public WatcherConfig(KubernetesClient kubernetesClient) {
        this.kubernetesClient = Objects.requireNonNull(kubernetesClient, "kubernetesClient cannot be null");
        this.kubernetesConfig = kubernetesClient.getConfiguration();
    }
    
    public KubernetesClient getKubernetesClient() {
        return kubernetesClient;
    }
    
    public Config getKubernetesConfig() {
        return kubernetesConfig;
    }
    
    public boolean isEnableLeaderElection() {
        return enableLeaderElection;
    }
    
    public WatcherConfig setEnableLeaderElection(boolean enableLeaderElection) {
        this.enableLeaderElection = enableLeaderElection;
        return this;
    }
    
    public String getLeaderElectionNamespace() {
        return leaderElectionNamespace;
    }
    
    public WatcherConfig setLeaderElectionNamespace(String leaderElectionNamespace) {
        this.leaderElectionNamespace = leaderElectionNamespace;
        return this;
    }
    
    public String getLeaderElectionName() {
        return leaderElectionName;
    }
    
    public WatcherConfig setLeaderElectionName(String leaderElectionName) {
        this.leaderElectionName = leaderElectionName;
        return this;
    }
    
    public Duration getLeaderElectionLeaseDuration() {
        return leaderElectionLeaseDuration;
    }
    
    public WatcherConfig setLeaderElectionLeaseDuration(Duration leaderElectionLeaseDuration) {
        this.leaderElectionLeaseDuration = leaderElectionLeaseDuration;
        return this;
    }
    
    public Duration getLeaderElectionRenewDeadline() {
        return leaderElectionRenewDeadline;
    }
    
    public WatcherConfig setLeaderElectionRenewDeadline(Duration leaderElectionRenewDeadline) {
        this.leaderElectionRenewDeadline = leaderElectionRenewDeadline;
        return this;
    }
    
    public Duration getLeaderElectionRetryPeriod() {
        return leaderElectionRetryPeriod;
    }
    
    public WatcherConfig setLeaderElectionRetryPeriod(Duration leaderElectionRetryPeriod) {
        this.leaderElectionRetryPeriod = leaderElectionRetryPeriod;
        return this;
    }
    
    public int getResyncIntervalSeconds() {
        return resyncIntervalSeconds;
    }
    
    public WatcherConfig setResyncIntervalSeconds(int resyncIntervalSeconds) {
        this.resyncIntervalSeconds = resyncIntervalSeconds;
        return this;
    }
    
    public Set<String> getWatchedNamespaces() {
        return watchedNamespaces;
    }
    
    public WatcherConfig addWatchedNamespace(String namespace) {
        this.watchedNamespaces.add(namespace);
        return this;
    }
    
    public WatcherConfig removeWatchedNamespace(String namespace) {
        this.watchedNamespaces.remove(namespace);
        return this;
    }
    
    public boolean isWatchAllNamespaces() {
        return watchAllNamespaces;
    }
    
    public WatcherConfig setWatchAllNamespaces(boolean watchAllNamespaces) {
        this.watchAllNamespaces = watchAllNamespaces;
        return this;
    }
    
    public int getWorkerThreads() {
        return workerThreads;
    }
    
    public WatcherConfig setWorkerThreads(int workerThreads) {
        this.workerThreads = workerThreads;
        return this;
    }
    
    public int getEventQueueSize() {
        return eventQueueSize;
    }
    
    public WatcherConfig setEventQueueSize(int eventQueueSize) {
        this.eventQueueSize = eventQueueSize;
        return this;
    }
    
    public boolean isEnableMetrics() {
        return enableMetrics;
    }
    
    public WatcherConfig setEnableMetrics(boolean enableMetrics) {
        this.enableMetrics = enableMetrics;
        return this;
    }
    
    public void close() {
        if (kubernetesClient != null) {
            kubernetesClient.close();
        }
    }
}