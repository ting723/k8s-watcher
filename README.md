# K8S Watcher SDK

一个高性能的Kubernetes资源监控SDK，支持实时感知资源变化，秒级响应，无需使用Job方式监控。

## 特性

- ✅ **多副本部署支持** - 内置Leader Election机制，支持多副本部署
- ✅ **实时感知资源变化** - 基于K8S Informer机制，实时感知资源变化
- ✅ **秒级响应** - 事件驱动架构，秒级响应资源变化
- ✅ **API简单** - 简洁的API设计，快速接入
- ✅ **Java 25支持** - 使用Java 25最新特性
- ✅ **Spring Boot集成** - 提供Spring Boot Starter，开箱即用
- ✅ **Java Module支持** - 支持JPMS模块化系统

## 快速开始

### Maven依赖

```xml
<dependency>
    <groupId>io.github.k8s-watcher</groupId>
    <artifactId>k8s-watcher-spring-boot-starter</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 配置

在`application.yml`中添加配置：

```yaml
k8s:
  watcher:
    enabled: true
    leader-election:
      enabled: true
      name: my-watcher
      lease-duration: 15s
      renew-deadline: 10s
      retry-period: 2s
    resync-interval-seconds: 600
    watch-all-namespaces: true
    worker-threads: 4
```

### 使用示例

#### 1. 监听资源事件

```java
import io.fabric8.kubernetes.api.model.Pod;
import io.github.k8s.watcher.core.event.ResourceEvent;
import io.github.k8s.watcher.core.listener.ResourceEventListener;
import org.springframework.stereotype.Component;

@Component
public class PodEventListener implements ResourceEventListener {
    
    @Override
    public void onEvent(ResourceEvent event) {
        if ("Pod".equals(event.getResourceType())) {
            System.out.println("Pod事件: " + event.getClass().getSimpleName() + 
                " - " + event.getNamespace() + "/" + event.getName());
        }
    }
}
```

#### 2. 动态监听资源

```java
import io.fabric8.kubernetes.api.model.Pod;
import io.github.k8s.watcher.core.K8sWatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WatcherController {
    
    @Autowired
    private K8sWatcher k8sWatcher;
    
    @GetMapping("/watch/pods")
    public String watchPods() {
        k8sWatcher.watch(Pod.class);
        return "开始监听Pod";
    }
    
    @GetMapping("/watch/deployments")
    public String watchDeployments() {
        k8sWatcher.watch(io.fabric8.kubernetes.api.model.apps.Deployment.class);
        return "开始监听Deployment";
    }
}
```

## 核心API

### K8sWatcher

主要的监控入口类。

```java
K8sWatcher watcher = new K8sWatcher(config);
watcher.start();

// 监听资源
watcher.watch(Pod.class);
watcher.watch(Service.class, "default");

// 添加事件监听器
watcher.addListener(event -> {
    System.out.println("收到事件: " + event);
});

// 停止监控
watcher.close();
```

### WatcherConfig

配置类，用于自定义监控行为。

```java
WatcherConfig config = new WatcherConfig()
    .setEnableLeaderElection(true)
    .setLeaderElectionName("my-watcher")
    .setResyncIntervalSeconds(600)
    .setWorkerThreads(4)
    .addWatchedNamespace("default")
    .setWatchAllNamespaces(false);
```

### ResourceEvent

资源事件基类，有以下实现：

- `ResourceAddedEvent` - 资源添加事件
- `ResourceModifiedEvent` - 资源修改事件
- `ResourceDeletedEvent` - 资源删除事件

## 架构设计

### 多副本部署

SDK内置了基于Kubernetes Lease对象的Leader Election机制，确保在多副本部署时只有一个实例作为Leader处理资源事件，其他副本处于Standby状态，当Leader失效时自动选举新的Leader。

### 实时感知

基于Kubernetes Informer机制，通过Watch API实时监听资源变化，无需轮询，实现真正的实时感知。

### 事件驱动

采用事件驱动架构，资源变化通过事件队列异步处理，支持多线程并发处理，确保高吞吐量。

## 项目结构

```
k8s-watcher/
├── k8s-watcher-core/              # 核心SDK模块
│   └── src/main/java/io/github/k8s/watcher/core/
│       ├── K8sWatcher.java        # 主监控类
│       ├── ResourceWatcher.java    # 资源监控器
│       ├── config/                 # 配置相关
│       ├── event/                  # 事件定义
│       ├── listener/               # 监听器接口
│       └── leader/                 # Leader选举
├── k8s-watcher-spring-boot-starter/ # Spring Boot集成模块
└── k8s-watcher-example/           # 示例应用
```

## 许可证

MIT License
