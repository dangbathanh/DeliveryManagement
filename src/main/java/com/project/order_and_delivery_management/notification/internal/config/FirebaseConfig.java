package com.project.order_and_delivery_management.notification.internal.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.io.IOException;

@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "notification.firebase",
        name = "enabled",
        havingValue = "true"
)
public class FirebaseConfig {

    private static final String FIREBASE_APP_NAME =
            "notification-firebase";

    private final NotificationProperties notificationProperties;

    @Bean(destroyMethod = "delete")
    public FirebaseApp notificationFirebaseApp()
            throws IOException {
        String projectId = notificationProperties
                .getFirebase()
                .getProjectId();

        if (!StringUtils.hasText(projectId)) {
            throw new IllegalStateException(
                    "Firebase project ID is required "
                            + "when Firebase notification is enabled"
            );
        }

        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(
                        GoogleCredentials
                                .getApplicationDefault()
                )
                .setProjectId(projectId.trim())
                .build();

        return FirebaseApp.initializeApp(
                options,
                FIREBASE_APP_NAME
        );
    }

    @Bean
    public FirebaseMessaging notificationFirebaseMessaging(
            FirebaseApp notificationFirebaseApp
    ) {
        return FirebaseMessaging.getInstance(
                notificationFirebaseApp
        );
    }
}