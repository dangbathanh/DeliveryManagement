package com.project.delivery.pricing.internal.repository.projection;

public interface DistanceTierView {

    long getFromDistanceMeters();

    Long getToDistanceMeters();

    long getFeePerStartedKilometer();
}
