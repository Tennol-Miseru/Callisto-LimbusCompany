package com.miseru.callisto.entity.client.renderer;

import net.minecraft.client.render.entity.CreeperEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.CreeperEntity;

public class MiniCreeperRenderer extends CreeperEntityRenderer {
    public MiniCreeperRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.16F;
    }

    @Override
    protected void scale(CreeperEntity entity, MatrixStack matrices, float tickDelta) {
        super.scale(entity, matrices, tickDelta);
        matrices.scale(0.42F, 0.42F, 0.42F);
    }
}
