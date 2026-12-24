package com.project.delivery.core.config;

import com.project.delivery.core.logging.CorrelationId;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchedulingConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(TaskSchedulingAutoConfiguration.class))
            .withUserConfiguration(SchedulingConfig.class, JobConfig.class);

    @Test
    void scheduledJob_runsOnOwnSchedulerWithNewCorrelationIdEachTime() {
        contextRunner.run(context -> {
            RecordingJob job = context.getBean(RecordingJob.class);

            JobRun first = job.runs.poll(10, TimeUnit.SECONDS);
            JobRun second = job.runs.poll(10, TimeUnit.SECONDS);

            assertNotNull(first);
            assertNotNull(second);
            assertTrue(first.threadName().startsWith("scheduling-"));
            assertTrue(CorrelationId.isValid(first.correlationId()));
            assertTrue(CorrelationId.isValid(second.correlationId()));
            assertNotEquals(first.correlationId(), second.correlationId());
        });
    }

    @Configuration
    @EnableScheduling
    static class JobConfig {

        @Bean
        ThreadPoolTaskScheduler messageBrokerTaskScheduler() {
            ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
            scheduler.setThreadNamePrefix("MessageBroker-");
            return scheduler;
        }

        @Bean
        RecordingJob recordingJob() {
            return new RecordingJob();
        }
    }

    static class RecordingJob {

        private final BlockingQueue<JobRun> runs = new LinkedBlockingQueue<>();

        @Scheduled(fixedDelay = 10)
        public void run() {
            runs.add(new JobRun(Thread.currentThread().getName(), MDC.get(CorrelationId.MDC_KEY)));
        }
    }

    private record JobRun(String threadName, String correlationId) {
    }
}
