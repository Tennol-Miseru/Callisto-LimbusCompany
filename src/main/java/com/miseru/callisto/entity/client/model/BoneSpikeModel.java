package com.miseru.callisto.entity.client.model;

import com.miseru.callisto.MiseruMod;
import com.miseru.callisto.entity.BoneSpikeEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class BoneSpikeModel extends GeoModel<BoneSpikeEntity> {
    private static final String[] VARIANTS = {"lance", "hook", "fork", "needle", "spine"};
    private static final Identifier[] MODELS = new Identifier[VARIANTS.length];
    private static final Identifier TEXTURE = Identifier.of(MiseruMod.MOD_ID, "textures/entity/callisto_bone_spike_texture.png");
    static {
        for (int i = 0; i < VARIANTS.length; i++) {
            String name = "callisto_bone_spike_" + VARIANTS[i];
            MODELS[i] = Identifier.of(MiseruMod.MOD_ID, "geo/entity/" + name + ".geo.json");
        }
    }
    private static final Identifier ANIMATION = Identifier.of(MiseruMod.MOD_ID, "animations/entity/callisto_bone_spike.animation.json");

    // GeckoLib 4.9.3 single-argument model resource API.
    @Override public Identifier getModelResource(BoneSpikeEntity animatable) {
        int variant = Math.floorMod(animatable.getVariant(), VARIANTS.length);
        if (animatable.isImpalement()) {
            return Identifier.of(MiseruMod.MOD_ID, "geo/entity/callisto_bone_spike_" + VARIANTS[variant] + "_impale.geo.json");
        }
        return MODELS[variant];
    }
    @Override public Identifier getTextureResource(BoneSpikeEntity animatable) { return TEXTURE; }

    @Override public Identifier getAnimationResource(BoneSpikeEntity animatable) { return ANIMATION; }
}
