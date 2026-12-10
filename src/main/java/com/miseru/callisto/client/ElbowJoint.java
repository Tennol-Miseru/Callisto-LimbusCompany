package com.miseru.callisto.client;

public interface ElbowJoint {
    void callisto$configureElbow(boolean right, boolean slim, boolean sleeve);
    void callisto$bend(float angle);
    float callisto$bendAngle();
}
