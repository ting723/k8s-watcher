package io.github.k8s.watcher.spring.annotation;

import io.github.k8s.watcher.spring.listener.K8sResourceListener;
import org.springframework.context.annotation.Import;

import java.lang.annotation.*;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(K8sResourceListener.class)
public @interface K8sWatch {
    
    Class<?> value();
    
    String namespace() default "";
}