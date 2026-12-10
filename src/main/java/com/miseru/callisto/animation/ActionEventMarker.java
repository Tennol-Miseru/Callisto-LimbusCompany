package com.miseru.callisto.animation;

public record ActionEventMarker(ActionEventType type, int tick) {
    public ActionEventMarker {
        if (type == null || tick < 0) throw new IllegalArgumentException("invalid action event");
    }
}
