package com.airesume.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class AsyncConfig {
    @Bean(name = "virtualTaskExecutor")
    public TaskExecutor virtualTaskExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setVirtualThreads(true);          // Spring 6.1+：每任务一个虚拟线程
        ex.setThreadNamePrefix("vt-");
        ex.initialize();
        return ex;
    }
}