package com.project.delivery.core.constant;

public final class KafkaTopics {

    public static final String ORDER_EVENTS = "order.events";
    public static final String DLT_SUFFIX = ".DLT";
    public static final String ORDER_EVENTS_DLT = ORDER_EVENTS + DLT_SUFFIX;

    private KafkaTopics() {
    }
}