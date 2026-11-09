package com.project.delivery.core.config;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.servlet.http.HttpServletRequest;
import lombok.NonNull;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Locale;

@Configuration
public class MessageConfig {

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver() {
            @Override
            @NonNull
            public Locale resolveLocale(@NonNull HttpServletRequest request) {
                String lang = request.getHeader("lang");
                if (StringUtils.hasText(lang)) {
                    return Locale.forLanguageTag(lang);
                }
                return super.resolveLocale(request);
            }
        };
        resolver.setDefaultLocale(Locale.forLanguageTag(BaseConstant.DEFAULT_LOCALE));
        return resolver;
    }

    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource =
                new ReloadableResourceBundleMessageSource();

        messageSource.setBasenames("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setCacheSeconds(10);
        messageSource.setFallbackToSystemLocale(false);
        messageSource.setDefaultLocale(
                Locale.forLanguageTag(BaseConstant.DEFAULT_LOCALE)
        );

        return messageSource;
    }

}
