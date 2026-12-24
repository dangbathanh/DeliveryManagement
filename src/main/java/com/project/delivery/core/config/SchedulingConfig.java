package com.project.delivery.core.config;

import com.project.delivery.core.logging.ScheduledJobCorrelationDecorator;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.task.ThreadPoolTaskSchedulerBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

@Configuration
@RequiredArgsConstructor
public class SchedulingConfig implements SchedulingConfigurer {

    private final ThreadPoolTaskSchedulerBuilder schedulerBuilder;

    @Bean(autowireCandidate = false)
    public ThreadPoolTaskScheduler scheduledJobTaskScheduler() {
        return schedulerBuilder
                .taskDecorator(new ScheduledJobCorrelationDecorator())
                .build();
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.setTaskScheduler(scheduledJobTaskScheduler());
    }
}
