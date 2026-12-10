package com.miseru.callisto.item.client;

import com.miseru.callisto.item.CallistoHatItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/** Separate renderer so NPC fit adjustments never affect the wearable player hat. */
public class CallistoNpcHatRenderer extends GeoArmorRenderer<CallistoHatItem> {
    public CallistoNpcHatRenderer() {
        super(new CallistoNpcHatModel());
    }
}
