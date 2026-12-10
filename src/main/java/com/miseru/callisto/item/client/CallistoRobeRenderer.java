package com.miseru.callisto.item.client;

import com.miseru.callisto.item.CallistoRobeItem;
import net.minecraft.entity.EquipmentSlot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/**
 * GeckoLib renderer for the full Callisto robe.
 * The robe is equipped in the chest slot, but its trouser legs are separate
 * GeoBones and must follow the wearer's animated biped legs as well.
 */
public class CallistoRobeRenderer extends GeoArmorRenderer<CallistoRobeItem> {
    public CallistoRobeRenderer() {
        super(new CallistoRobeModel());
    }

    @Override
    protected void applyBaseTransformations(net.minecraft.client.render.entity.model.BipedEntityModel<?> wearer) {
        super.applyBaseTransformations(wearer);
        GeoBone hem = getGeoModel().getBone("robe_hem").orElse(null);
        if (hem == null) return;
        float stride = Math.abs(wearer.leftLeg.pitch - wearer.rightLeg.pitch) * 0.5F;
        float speed = currentEntity instanceof net.minecraft.entity.LivingEntity living
                ? living.limbAnimator.getSpeed() : 0;
        float open = Math.min(1, speed * .68F + stride * .55F);
        hem.setScaleX(.92F + .15F * open);
        hem.setScaleZ(.98F + .60F * open);
        hem.setRotX(-.08F * open);
    }

    @Override
    public GeoBone getBodyBone(GeoModel<CallistoRobeItem> model) {
        return model.getBone("body").orElse(null);
    }

    @Override
    public GeoBone getRightArmBone(GeoModel<CallistoRobeItem> model) {
        return model.getBone("rightArm").orElse(null);
    }

    @Override
    public GeoBone getLeftArmBone(GeoModel<CallistoRobeItem> model) {
        return model.getBone("leftArm").orElse(null);
    }

    @Override
    public GeoBone getRightLegBone(GeoModel<CallistoRobeItem> model) {
        return model.getBone("rightLeg").orElse(null);
    }

    @Override
    public GeoBone getLeftLegBone(GeoModel<CallistoRobeItem> model) {
        return model.getBone("leftLeg").orElse(null);
    }

    @Override
    protected void applyBoneVisibilityBySlot(EquipmentSlot currentSlot) {
        super.applyBoneVisibilityBySlot(currentSlot);
        if (currentSlot == EquipmentSlot.CHEST) {
            // The robe is a chest-slot item, but these two model bones are its trouser legs.
            // This is a full-length robe stored in the CHEST slot. Vanilla hides leg
            // segments for chest armor, so explicitly keep the robe's trouser bones visible.
            setBoneVisible(this.rightLeg, true);
            setBoneVisible(this.leftLeg, true);
        }
    }
}
