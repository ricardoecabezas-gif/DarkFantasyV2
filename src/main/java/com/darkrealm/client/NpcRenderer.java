package com.darkrealm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Renderer humanoide para skins de jugador 64x64. Cambia entre brazos anchos y finos (slim)
 * según la skin de cada entidad, así cada variante se ve como fue dibujada.
 */
public class NpcRenderer<T extends Mob> extends HumanoidMobRenderer<T, DarkHumanoidModel<T>> {
    private final Function<T, ResourceLocation> textureFn;
    private final Predicate<T> slimFn;
    private final DarkHumanoidModel<T> wideModel;
    private final DarkHumanoidModel<T> slimModel;

    public NpcRenderer(EntityRendererProvider.Context ctx, Function<T, ResourceLocation> textureFn) {
        this(ctx, textureFn, e -> false, DarkHumanoidModel.Style.NORMAL);
    }

    public NpcRenderer(EntityRendererProvider.Context ctx, Function<T, ResourceLocation> textureFn,
                       Predicate<T> slimFn, DarkHumanoidModel.Style style) {
        super(ctx, new DarkHumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false, style), 0.5F);
        this.wideModel = this.model;
        this.slimModel = new DarkHumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true, style);
        this.textureFn = textureFn;
        this.slimFn = slimFn;
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getModelManager()));
    }

    @Override
    public void render(T entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        this.model = slimFn.test(entity) ? slimModel : wideModel;
        super.render(entity, yaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return textureFn.apply(entity);
    }
}
