package com.miseru.callisto.item.client;

import com.miseru.callisto.MiseruMod;
import com.miseru.callisto.item.CallistoRobeItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class CallistoRobeModel extends GeoModel<CallistoRobeItem> {
    private static final Identifier MODEL = Identifier.of(MiseruMod.MOD_ID, "geo/armor/callisto_robe.geo.json");
    private static final Identifier TEXTURE = Identifier.of(MiseruMod.MOD_ID, "textures/armor/callisto_robe.png");
    private static final Identifier ANIMATION = Identifier.of(MiseruMod.MOD_ID, "animations/armor/callisto_robe.animation.json");

    @Override public Identifier getModelResource(CallistoRobeItem animatable) { return MODEL; }
    @Override public Identifier getTextureResource(CallistoRobeItem animatable) { return TEXTURE; }
    @Override public Identifier getAnimationResource(CallistoRobeItem animatable) { return ANIMATION; }
}
