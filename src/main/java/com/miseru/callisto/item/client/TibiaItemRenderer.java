package com.miseru.callisto.item.client;

import com.miseru.callisto.item.TibiaItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class TibiaItemRenderer extends GeoItemRenderer<TibiaItem> {
    public TibiaItemRenderer() {
        super(new TibiaModel());
    }
}