package com.miseru.callisto.item.client;

import com.miseru.callisto.MiseruMod;
import com.miseru.callisto.item.CallistoHatItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class CallistoHatModel extends GeoModel<CallistoHatItem> {
    private static final Identifier MODEL = Identifier.of(MiseruMod.MOD_ID, "geo/armor/callisto_hat.geo.json");
    private static final Identifier TEXTURE = Identifier.of(MiseruMod.MOD_ID, "textures/armor/callisto_hat.png");
    private static final Identifier ANIMATION = Identifier.of(MiseruMod.MOD_ID, "animations/armor/callisto_hat.animation.json");

    // GeckoLib 4.9.3 single-argument model resource API.
    @Override public Identifier getModelResource(CallistoHatItem animatable) { return MODEL; }
    @Override public Identifier getTextureResource(CallistoHatItem animatable) { return TEXTURE; }

    @Override public Identifier getAnimationResource(CallistoHatItem animatable) { return ANIMATION; }
}
