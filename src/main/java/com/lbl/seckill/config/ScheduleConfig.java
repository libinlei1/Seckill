package com.lbl.seckill.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * @ClassName: ScheduleConfig
 * @Description: 调度和异步任务配置
 * @Author: lbl
 * @Date: 2025/10/28 16:08
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Configuration
@EnableAsync
public class ScheduleConfig {

    @Bean
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(4);
        scheduler.setThreadNamePrefix("seckill-delay-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        return scheduler;
    }

    /**
     * 配置异步任务线程池，用于WebSocket推送等异步操作
     * 避免阻塞抢答主流程
     */
    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数：同时处理异步任务的线程数
        executor.setCorePoolSize(10);
        // 最大线程数：高峰期最多创建的线程数
        executor.setMaxPoolSize(20);
        // 队列容量：核心线程繁忙时，任务进入队列
        executor.setQueueCapacity(200);
        // 线程名称前缀，便于排查问题
        executor.setThreadNamePrefix("async-websocket-");
        // 拒绝策略：队列满时，由调用线程执行（降级处理）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 优雅关闭：等待任务完成
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 最多等待60秒
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
}
