package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.darkrealm.entity.FrostKingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** El Rey Helado: más grande que un humano y sentado en su trono mientras duerme. */
public class FrostKingRenderer extends NpcRenderer<FrostKingEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(DarkRealm.MODID, "textures/entity/frost_king.png");
    private static final float SCALE = 1.35F;

    public FrostKingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, e -> TEX, e -> false, DarkHumanoidModel.Style.NORMAL);
        this.shadowRadius = 0.8F;
    }

    @Override
    protected void scale(FrostKingEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public void render(FrostKingEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        poseStack.pushPose();
        if (entity.isDormant()) poseStack.translate(0.0D, -0.62D * SCALE, 0.0D);
        super.render(entity, yaw, partialTicks, poseStack, buffer, light);
        poseStack.popPose();
    }
}
