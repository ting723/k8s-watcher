package io.github.k8s.watcher.spring.config;

import io.github.k8s.watcher.spring.properties.K8sWatcherProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(K8sWatcherProperties.class)
public class K8sWatcherAutoConfiguration {
}