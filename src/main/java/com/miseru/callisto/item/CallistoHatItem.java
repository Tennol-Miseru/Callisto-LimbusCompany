package com.miseru.callisto.item;

import com.miseru.callisto.entity.CallistoEntity;
import com.miseru.callisto.item.client.CallistoHatRenderer;
import com.miseru.callisto.item.client.CallistoNpcHatRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;

public class CallistoHatItem extends ArmorItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CallistoHatItem(Settings settings) {
        super(ArmorMaterials.LEATHER, Type.HELMET, settings);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "HatController", 0, state -> PlayState.STOP));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return this.cache; }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoArmorRenderer<CallistoHatItem> playerRenderer;
            private GeoArmorRenderer<CallistoHatItem> callistoNpcRenderer;

            @Override
            public <T extends LivingEntity> BipedEntityModel<?> getGeoArmorRenderer(
                    T livingEntity, ItemStack itemStack, EquipmentSlot equipmentSlot,
                    BipedEntityModel<T> original) {
                if (livingEntity instanceof CallistoEntity) {
                    if (this.callistoNpcRenderer == null) {
                        this.callistoNpcRenderer = new CallistoNpcHatRenderer();
                    }
                    return this.callistoNpcRenderer;
                }

                if (this.playerRenderer == null) {
                    this.playerRenderer = new CallistoHatRenderer();
                }
                return this.playerRenderer;
            }
        });
    }
}
