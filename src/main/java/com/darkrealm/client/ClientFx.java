package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.darkrealm.net.FxPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** Efectos de pantalla: temblor de cámara, destello, golpe de FOV (impact frames) y viñeta roja de la luna de sangre. */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID, value = Dist.CLIENT)
public class ClientFx {
    private static final ResourceLocation VIGNETTE = new ResourceLocation(DarkRealm.MODID, "textures/gui/vignette.png");
    private static final Random RNG = new Random();

    private static float shakeAmp, shakeTime, shakeMax = 1;
    private static int flashColor;
    private static float flashTime, flashMax = 1;
    private static float fovAmp, fovTime, fovMax = 1;
    private static float pulse;

    public static void handle(int type, float a, float b, int c) {
        switch (type) {
            case FxPacket.SHAKE -> {
                shakeAmp = Math.max(shakeAmp * (shakeTime / shakeMax), a);
                shakeTime = shakeMax = Math.max(1, b);
            }
            case FxPacket.FLASH -> {
                flashColor = c;
                flashTime = flashMax = Math.max(1, b);
            }
            case FxPacket.FOV_PUNCH -> {
                fovAmp = a;
                fovTime = fovMax = Math.max(1, b);
            }
            case FxPacket.SKY_DRAGON -> SkyDragonClient.start(c);
            default -> {
            }
        }
    }

    public static void pulse(float p) {
        pulse = Math.max(pulse, p);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        if (shakeTime > 0) shakeTime--;
        if (flashTime > 0) flashTime--;
        if (fovTime > 0) fovTime--;
        pulse = Math.max(0, pulse - 0.04F);
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        if (shakeTime <= 0) return;
        float s = shakeAmp * (shakeTime / shakeMax);
        e.setYaw(e.getYaw() + (RNG.nextFloat() - 0.5F) * s * 3.0F);
        e.setPitch(e.getPitch() + (RNG.nextFloat() - 0.5F) * s * 3.0F);
        e.setRoll(e.getRoll() + (RNG.nextFloat() - 0.5F) * s * 5.0F);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov e) {
        if (fovTime <= 0) return;
        float k = 1F - fovTime / fovMax; // 0 -> 1
        double punch = fovAmp * Mth.sin(k * (float) Math.PI);
        e.setFOV(e.getFOV() * (1.0 - punch));
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post e) {
        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();

        float moon = BloodMoonClient.intensity();
        if (moon > 0.01F) {
            float a = moon * (0.45F + 0.35F * pulse);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(0.55F, 0.0F, 0.02F, a);
            g.blit(VIGNETTE, 0, 0, w, h, 0F, 0F, 256, 256, 256, 256);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            RenderSystem.disableBlend();
        }
        if (flashTime > 0) {
            float k = flashTime / flashMax;
            int baseA = (flashColor >>> 24) & 0xFF;
            int a = (int) (baseA * k * k);
            if (a > 0) g.fill(0, 0, w, h, (a << 24) | (flashColor & 0xFFFFFF));
        }
    }
}
