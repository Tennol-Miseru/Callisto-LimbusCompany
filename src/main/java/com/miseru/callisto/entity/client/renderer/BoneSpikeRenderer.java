package com.miseru.callisto.entity.client.renderer;

import com.miseru.callisto.entity.BoneSpikeEntity;
import com.miseru.callisto.entity.client.model.BoneSpikeModel;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.math.Box;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BoneSpikeRenderer extends GeoEntityRenderer<BoneSpikeEntity> {
    public BoneSpikeRenderer(EntityRendererFactory.Context context) {
        super(context, new BoneSpikeModel());
        this.shadowRadius = 0.25F;
    }

    /**
     * Keep the full three-block visual mesh in the frustum even though its physical box is
     * tiny. Distance culling is deliberately not used: the tear field is only 13.5 blocks
     * across, so every spike is already inside any sane cut-off and a distance test only
     * risks removing spikes without saving any frames.
     */
    @Override
    public boolean shouldRender(BoneSpikeEntity entity, Frustum frustum, double x, double y, double z) {
        Box visualBounds = entity.getBoundingBox().expand(3.2D, 3.2D, 3.2D);
        return frustum.isVisible(visualBounds);
    }
}
