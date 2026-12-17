package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Luna de sangre del cliente: luna roja con halo palpitante, cielo teñido de carmesí, niebla roja más densa,
 * ceniza/gotas rojas en el aire, latidos lejanos y (vía BloodMoonSkyEffects) iluminación roja del mundo.
 */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID, value = Dist.CLIENT)
public class BloodMoonClient {
    private static final ResourceLocation TEX = new ResourceLocation(DarkRealm.MODID, "textures/environment/blood_moon.png");
    private static final ResourceLocation GLOW = new ResourceLocation(DarkRealm.MODID, "textures/environment/blood_moon_glow.png");
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.55F, 0.02F, 0.03F), 1.3F);
    private static boolean active = false;
    private static float intensity = 0F;
    private static float prevIntensity = 0F;
    private static int heartbeat = 300;

    public static void setActive(boolean a) {
        active = a;
    }

    public static float intensity() {
        return intensity;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        prevIntensity = intensity;
        if (mc.level == null) {
            intensity = 0F;
            active = false;
            return;
        }
        boolean overworld = mc.level.dimension() == Level.OVERWORLD;
        intensity = Mth.clamp(intensity + (active && overworld ? 0.004F : -0.006F), 0F, 1F);
        if (intensity <= 0.05F || mc.isPaused()) return;

        LocalPlayer p = mc.player;
        if (p == null) return;
        RandomSource r = mc.level.random;
        // ceniza y gotas de sangre flotando en el aire
        int n = (int) (intensity * 3);
        for (int i = 0; i < n; i++) {
            double x = p.getX() + (r.nextDouble() - 0.5) * 28;
            double y = p.getY() + r.nextDouble() * 12 + 1;
            double z = p.getZ() + (r.nextDouble() - 0.5) * 28;
            if (r.nextInt(3) == 0) mc.level.addParticle(ParticleTypes.ASH, x, y, z, 0, 0, 0);
            else mc.level.addParticle(BLOOD, x, y, z, 0, -0.03, 0);
        }
        if (r.nextInt(25) == 0) {
            mc.level.addParticle(ParticleTypes.CRIMSON_SPORE, p.getX() + (r.nextDouble() - 0.5) * 10, p.getY() + 2, p.getZ() + (r.nextDouble() - 0.5) * 10, 0, 0, 0);
        }
        // latidos lejanos
        if (--heartbeat <= 0) {
            heartbeat = 500 + r.nextInt(700);
            mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.45F * intensity, 0.6F, false);
            ClientFx.pulse(0.6F);
        }
    }

    private static float lerpIntensity(float pt) {
        return Mth.lerp(pt, prevIntensity, intensity);
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        ClientLevel level = Minecraft.getInstance().level;
        float k = lerpIntensity(e.getPartialTick());
        if (level == null || level.dimension() != Level.OVERWORLD || k <= 0.01F) return;

        PoseStack ps = e.getPoseStack();
        float time = (level.getGameTime() % 100000L) + e.getPartialTick();
        float pulse = 1.0F + Mth.sin(time * 0.05F) * 0.06F;

        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        // 1) cúpula carmesí que tiñe el cielo (más intensa en el horizonte)
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f sky = ps.last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] elev = {-20F, 0F, 12F, 30F, 55F, 90F};
        float[] alpha = {0.55F, 0.50F, 0.40F, 0.30F, 0.22F, 0.18F};
        int seg = 32;
        float rad = 90F;
        for (int i = 0; i < elev.length - 1; i++) {
            float e0 = elev[i] * Mth.DEG_TO_RAD, e1 = elev[i + 1] * Mth.DEG_TO_RAD;
            float a0 = alpha[i] * k, a1 = alpha[i + 1] * k;
            for (int s = 0; s < seg; s++) {
                float t0 = s * ((float) (Math.PI * 2.0)) / seg, t1 = (s + 1) * ((float) (Math.PI * 2.0)) / seg;
                vtx(b, sky, rad, e0, t0, a0);
                vtx(b, sky, rad, e0, t1, a0);
                vtx(b, sky, rad, e1, t1, a1);
                vtx(b, sky, rad, e1, t0, a1);
            }
        }
        BufferUploader.drawWithShader(b.end());

        // 2) halo y luna (posición de la luna vanilla)
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-90.0F));
        ps.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(e.getPartialTick()) * 360.0F));
        Matrix4f m = ps.last().pose();

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShaderTexture(0, GLOW);
        RenderSystem.setShaderColor(1F, 0.25F, 0.2F, 0.55F * k);
        quad(m, 118F * pulse, -99.0F);
        RenderSystem.setShaderColor(1F, 0.35F, 0.25F, 0.85F * k);
        quad(m, 62F * (2.0F - pulse), -99.5F);

        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, TEX);
        RenderSystem.setShaderColor(1F, 1F, 1F, k);
        quad(m, 34F, -100.0F);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        ps.popPose();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void vtx(BufferBuilder b, Matrix4f m, float r, float elev, float az, float a) {
        float x = Mth.cos(elev) * Mth.sin(az) * r;
        float y = Mth.sin(elev) * r;
        float z = Mth.cos(elev) * Mth.cos(az) * r;
        b.vertex(m, x, y, z).color(0.55F, 0.02F, 0.03F, a).endVertex();
    }

    private static void quad(Matrix4f m, float k, float y) {
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.vertex(m, -k, y, k).uv(1F, 1F).endVertex();
        b.vertex(m, k, y, k).uv(0F, 1F).endVertex();
        b.vertex(m, k, y, -k).uv(0F, 0F).endVertex();
        b.vertex(m, -k, y, -k).uv(1F, 0F).endVertex();
        BufferUploader.drawWithShader(b.end());
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor e) {
        float k = lerpIntensity((float) e.getPartialTick());
        if (k <= 0.01F) return;
        float f = k * 0.8F;
        e.setRed(Mth.lerp(f, e.getRed(), 0.40F));
        e.setGreen(Mth.lerp(f, e.getGreen(), 0.015F));
        e.setBlue(Mth.lerp(f, e.getBlue(), 0.025F));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog e) {
        float k = lerpIntensity((float) e.getPartialTick());
        if (k <= 0.01F || e.getType() != FogType.NONE || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        float far = e.getFarPlaneDistance();
        e.setNearPlaneDistance(Mth.lerp(k, e.getNearPlaneDistance(), far * 0.15F));
        e.setFarPlaneDistance(Mth.lerp(k, far, Math.max(48F, far * 0.7F)));
        e.setCanceled(true);
    }
}
