package com.darkrealm.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Efectos del Overworld (idénticos a vanilla) + iluminación roja durante la luna de sangre:
 * la luz del cielo se tiñe de carmesí y la luz de antorchas se conserva casi intacta.
 */
public class BloodMoonSkyEffects extends DimensionSpecialEffects.OverworldEffects {

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker,
                                     float skyLight, int pixelX, int pixelY, Vector3f colors) {
        float k = BloodMoonClient.intensity();
        if (k <= 0.001F) return;
        float sky = pixelY / 15.0F;     // nivel de luz del cielo en este píxel del lightmap
        float block = pixelX / 15.0F;   // nivel de luz de bloques (antorchas)
        float w = k * (0.30F + 0.70F * sky) * (1.0F - 0.65F * block);
        float r = colors.x(), g = colors.y(), b = colors.z();
        float lum = Math.max(r, Math.max(g, b));
        float nr = Mth.clamp(lum * 1.08F + 0.085F * sky * sky, 0F, 1F);
        float ng = lum * 0.30F;
        float nb = lum * 0.28F;
        colors.set(Mth.lerp(w, r, nr), Mth.lerp(w, g, ng), Mth.lerp(w, b, nb));
    }
}
