package com.project.delivery.core.config;

import com.project.delivery.core.constant.BaseConstant;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of(BaseConstant.DEFAULT_TIMEZONE));
    }
}
