package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Dragón rojo muy oscuro que cruza el cielo de la luna de sangre, batiendo las alas,
 * alejándose hacia el horizonte mientras ruge. Puramente visual: no ataca ni rompe nada.
 */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID, value = Dist.CLIENT)
public class SkyDragonClient {
    private static final ResourceLocation TEX = new ResourceLocation(DarkRealm.MODID, "textures/environment/sky_dragon.png");
    private static final ResourceLocation GLOW = new ResourceLocation(DarkRealm.MODID, "textures/environment/blood_moon_glow.png");
    private static final int FRAMES = 8;
    private static final int DURATION = 640;

    private static boolean active;
    private static int ticks;
    private static float baseAz;
    private static float sweep;
    private static float startElev;

    public static void start(int seed) {
        Random r = new Random(seed);
        active = true;
        ticks = 0;
        LocalPlayer p = Minecraft.getInstance().player;
        float look = p != null ? p.getYRot() : 0F;
        // aparece por delante del jugador, ligeramente a un lado, y se aleja
        baseAz = (float) Math.toRadians(-look) + (r.nextFloat() - 0.5F) * 0.9F;
        sweep = (r.nextBoolean() ? 1F : -1F) * (float) Math.toRadians(70 + r.nextInt(40));
        startElev = (float) Math.toRadians(30 + r.nextInt(14));
        roar(1.0F, 0.55F);
    }

    /** Dirección en el cielo (unitaria) en el instante t (0..1). */
    private static Vector3f dir(float t) {
        float az = baseAz + sweep * t;
        float el = Mth.lerp(t, startElev, (float) Math.toRadians(7));
        return new Vector3f(Mth.cos(el) * Mth.sin(az), Mth.sin(el), Mth.cos(el) * Mth.cos(az));
    }

    private static void roar(float vol, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mc.level == null || p == null) return;
        Vector3f d = dir(Math.min(1F, ticks / (float) DURATION));
        mc.level.playLocalSound(p.getX() + d.x() * 12, p.getY() + d.y() * 12, p.getZ() + d.z() * 12,
                SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, vol * 4.0F, pitch, false);
    }

    private static void flap(float vol) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mc.level == null || p == null) return;
        Vector3f d = dir(Math.min(1F, ticks / (float) DURATION));
        mc.level.playLocalSound(p.getX() + d.x() * 10, p.getY() + d.y() * 10, p.getZ() + d.z() * 10,
                SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, vol, 0.55F, false);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !active || Minecraft.getInstance().isPaused()) return;
        if (Minecraft.getInstance().level == null) {
            active = false;
            return;
        }
        ticks++;
        float t = ticks / (float) DURATION;
        if (ticks % 24 == 0) flap(Math.max(0.15F, 2.2F * (1F - t)));
        if (ticks == 150) roar(0.9F, 0.5F);
        if (ticks == 330) roar(0.6F, 0.45F);
        if (ticks == 520) roar(0.35F, 0.4F);
        if (ticks >= DURATION) active = false;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (!active || e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        float tt = (ticks + e.getPartialTick()) / DURATION;
        if (tt >= 1F) return;
        Vector3f d = dir(tt);
        Vector3f d2 = dir(Math.min(1F, tt + 0.01F));
        Vector3f up = new Vector3f(0, 1, 0);
        Vector3f right = new Vector3f(d).cross(up).normalize();
        Vector3f upv = new Vector3f(right).cross(d).normalize();
        Vector3f motion = new Vector3f(d2).sub(d);
        boolean flip = motion.dot(right) < 0; // el sprite mira a la derecha

        float size = Mth.lerp((float) Math.pow(tt, 0.8), 30F, 5F);
        float alpha = Math.min(1F, tt / 0.05F) * Math.min(1F, (1F - tt) / 0.15F);
        float dist = 95F;
        Vector3f c = new Vector3f(d).mul(dist);
        float bob = Mth.sin((ticks + e.getPartialTick()) * 0.26F) * size * 0.04F;
        c.add(new Vector3f(upv).mul(bob));

        int frame = (int) ((ticks + e.getPartialTick()) / 3F) % FRAMES;
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES;
        if (flip) {
            float tmp = u0;
            u0 = u1;
            u1 = tmp;
        }

        Matrix4f m = e.getPoseStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        // brillo rojizo tenue detrás del dragón
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, GLOW);
        RenderSystem.setShaderColor(1F, 0.15F, 0.1F, 0.25F * alpha);
        billboard(m, new Vector3f(c).mul(1.01F), right, upv, size * 0.9F, size * 0.6F, 0, 1, 0, 1);

        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, TEX);
        RenderSystem.setShaderColor(1F, 1F, 1F, alpha);
        billboard(m, c, right, upv, size, size * 0.8F, u0, u1, 0F, 1F);

        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void billboard(Matrix4f m, Vector3f c, Vector3f right, Vector3f up, float hw, float hh,
                                  float u0, float u1, float v0, float v1) {
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        put(b, m, c, right, up, -hw, -hh).uv(u0, v1).endVertex();
        put(b, m, c, right, up, hw, -hh).uv(u1, v1).endVertex();
        put(b, m, c, right, up, hw, hh).uv(u1, v0).endVertex();
        put(b, m, c, right, up, -hw, hh).uv(u0, v0).endVertex();
        BufferUploader.drawWithShader(b.end());
    }

    private static VertexConsumer put(BufferBuilder b, Matrix4f m, Vector3f c, Vector3f r, Vector3f u, float x, float y) {
        return b.vertex(m, c.x() + r.x() * x + u.x() * y, c.y() + r.y() * x + u.y() * y, c.z() + r.z() * x + u.z() * y);
    }
}
