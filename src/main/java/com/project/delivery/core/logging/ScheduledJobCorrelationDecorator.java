package com.project.delivery.core.logging;

import org.jspecify.annotations.NonNull;
import org.springframework.core.task.TaskDecorator;

public class ScheduledJobCorrelationDecorator implements TaskDecorator {

    @Override
    @NonNull
    public Runnable decorate(@NonNull Runnable runnable) {
        return () -> {
            CorrelationId.set(CorrelationId.generate());
            try {
                runnable.run();
            } finally {
                CorrelationId.clear();
            }
        };
    }
}
