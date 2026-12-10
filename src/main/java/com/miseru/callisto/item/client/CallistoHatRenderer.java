package com.miseru.callisto.item.client;

import com.miseru.callisto.item.CallistoHatItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class CallistoHatRenderer extends GeoArmorRenderer<CallistoHatItem> {
    public CallistoHatRenderer() {
        super(new CallistoHatModel());
        // Match the anchor bone supplied by the user's GeckoLib geometry.
    }
}
