package com.darkrealm;

import com.darkrealm.net.FxPacket;
import com.darkrealm.net.ModNetwork;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Utilidades de VFX/SFX del lado del servidor. */
public final class Fx {
    private Fx() {
    }

    /** Busca un sonido por id (vanilla o de otro mod). Evita depender de si es Holder o SoundEvent. */
    public static SoundEvent sound(String id) {
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
        return s != null ? s : SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    public static void play(ServerLevel level, double x, double y, double z, SoundEvent s, float vol, float pitch) {
        level.playSound(null, x, y, z, s, SoundSource.HOSTILE, vol, pitch);
    }

    public static void play(ServerLevel level, Vec3 p, String id, float vol, float pitch) {
        play(level, p.x, p.y, p.z, sound(id), vol, pitch);
    }

    /** Anillo horizontal de partículas. */
    public static void ring(ServerLevel level, ParticleOptions p, double cx, double y, double cz, double r, int points, double phase) {
        for (int i = 0; i < points; i++) {
            double a = phase + i * Math.PI * 2 / points;
            level.sendParticles(p, cx + Math.cos(a) * r, y, cz + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** Partícula que se mueve en una dirección (count=0 usa dx,dy,dz como velocidad). */
    public static void moving(ServerLevel level, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz, double speed) {
        level.sendParticles(p, x, y, z, 0, vx, vy, vz, speed);
    }

    /** Columna vertical de partículas. */
    public static void column(ServerLevel level, ParticleOptions p, double x, double y, double z, double height, int count) {
        for (int i = 0; i < count; i++) {
            level.sendParticles(p, x, y + height * i / Math.max(1, count - 1), z, 1, 0.08, 0.05, 0.08, 0.01);
        }
    }

    public static List<ServerPlayer> playersNear(ServerLevel level, Vec3 c, double radius) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(c) <= radius * radius) out.add(p);
        }
        return out;
    }

    /** Temblor + destello + golpe de FOV a los jugadores cercanos. color = ARGB del destello. */
    public static void impact(ServerLevel level, Vec3 c, double radius, float shake, int flashColor, int ticks) {
        for (ServerPlayer p : playersNear(level, c, radius)) {
            double d = Math.sqrt(p.position().distanceToSqr(c));
            float falloff = (float) Math.max(0.25, 1.0 - d / radius);
            ModNetwork.sendTo(p, new FxPacket(FxPacket.SHAKE, shake * falloff, ticks, 0));
            if (flashColor != 0) ModNetwork.sendTo(p, new FxPacket(FxPacket.FLASH, 1F, Math.max(6, ticks / 2), flashColor));
            ModNetwork.sendTo(p, new FxPacket(FxPacket.FOV_PUNCH, 0.12F * falloff, 14, 0));
        }
    }

    public static void title(ServerPlayer p, Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        if (subtitle != null) p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
