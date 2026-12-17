package com.darkrealm.lore;

import com.darkrealm.BloodMoonHandler;
import com.darkrealm.DarkRealm;
import com.darkrealm.Fx;
import com.darkrealm.ModEntities;
import com.darkrealm.entity.RoyalKnightEntity;
import com.darkrealm.entity.RoyalNpcEntity;
import com.darkrealm.entity.WizardEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Invasiones: si el jugador está en un reino (castillo con nobles/caballeros) o en una aldea,
 * de vez en cuando una legión de magos esqueletos, esqueletos oscuros y caballeros oscuros ataca en dos oleadas.
 */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID)
public final class InvasionManager {
    private static final int CHECK_INTERVAL = 1200;       // cada minuto
    private static final long PLAYER_COOLDOWN = 36000L;   // 1,5 días de juego entre invasiones por jugador
    private static final int TIMEOUT = 7200;              // 6 minutos
    private static final String TAG = "darkrealm_invader";

    private static final List<Invasion> ACTIVE = new ArrayList<>();

    private static final class Invasion {
        final ServerLevel level;
        final BlockPos center;
        final Set<UUID> mobs = new HashSet<>();
        final ServerBossEvent bar = new ServerBossEvent(Component.translatable("invasion.darkrealm.bar").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
        int wave = 1;
        int ticks;
        int total;

        Invasion(ServerLevel level, BlockPos center) {
            this.level = level;
            this.center = center;
        }
    }

    private InvasionManager() {
    }

    public static boolean isKingdom(ServerLevel level, BlockPos pos) {
        if (level.isVillage(pos)) return true;
        AABB box = new AABB(pos).inflate(48, 24, 48);
        int count = level.getEntitiesOfClass(PathfinderMob.class, box,
                e -> e instanceof RoyalNpcEntity || e instanceof RoyalKnightEntity || e instanceof WizardEntity).size();
        return count >= 2;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;

        // invasiones activas
        Iterator<Invasion> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Invasion inv = it.next();
            if (inv.level != level) continue;
            if (tickInvasion(inv)) {
                inv.bar.removeAllPlayers();
                it.remove();
            }
        }

        if (level.getGameTime() % CHECK_INTERVAL != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            if (level.getGameTime() - PlayerMemory.getLong(p, PlayerMemory.LAST_INVASION) < PLAYER_COOLDOWN) continue;
            if (isNearActive(p.blockPosition())) continue;
            if (!isKingdom(level, p.blockPosition())) continue;
            boolean night = Dialogue.phase(level) == Dialogue.Phase.NIGHT;
            float chance = BloodMoonHandler.active ? 0.22F : night ? 0.08F : 0.04F;
            if (level.random.nextFloat() < chance) start(level, p.blockPosition());
        }
    }

    private static boolean isNearActive(BlockPos pos) {
        for (Invasion i : ACTIVE) if (i.center.distSqr(pos) < 128 * 128) return true;
        return false;
    }

    public static void start(ServerLevel level, BlockPos center) {
        Invasion inv = new Invasion(level, center);
        ACTIVE.add(inv);
        Vec3 c = Vec3.atCenterOf(center);
        for (ServerPlayer p : Fx.playersNear(level, c, 96)) {
            PlayerMemory.setLong(p, PlayerMemory.LAST_INVASION, level.getGameTime());
            inv.bar.addPlayer(p);
            Fx.title(p, Component.translatable("invasion.darkrealm.title").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                    Component.translatable("invasion.darkrealm.subtitle").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC), 10, 70, 20);
            p.playNotifySound(Fx.sound("event.raid.horn"), SoundSource.HOSTILE, 64F, 0.8F);
            p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5F, 0.7F);
        }
        Fx.impact(level, c, 96, 0.35F, 0x60600000, 20);
        spawnWave(inv, 1);
    }

    private static void spawnWave(Invasion inv, int wave) {
        ServerLevel level = inv.level;
        int n = wave == 1 ? 4 + level.random.nextInt(3) : 3 + level.random.nextInt(3);
        double baseAng = level.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double ang = baseAng + (level.random.nextDouble() - 0.5) * 1.6;
            double dist = 20 + level.random.nextDouble() * 10;
            int x = (int) (inv.center.getX() + Math.cos(ang) * dist);
            int z = (int) (inv.center.getZ() + Math.sin(ang) * dist);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            EntityType<? extends Mob> type = pickType(level, wave, i);
            Mob m = type.create(level);
            if (m == null) continue;
            m.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
            m.setPersistenceRequired();
            m.addTag(TAG);
            Player target = level.getNearestPlayer(m, 64);
            if (target != null && !target.isCreative()) m.setTarget(target);
            level.addFreshEntity(m);
            inv.mobs.add(m.getUUID());
            inv.total++;
            // portal de almas por donde llega cada invasor
            double px = m.getX(), py = m.getY(), pz = m.getZ();
            Fx.column(level, ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 3.0, 12);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, px, py + 1, pz, 40, 0.4, 1.0, 0.4, 0.1);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, px, py + 0.5, pz, 15, 0.4, 0.3, 0.4, 0.02);
            Fx.ring(level, ParticleTypes.SOUL, px, py + 0.1, pz, 1.2, 10, 0);
            Fx.play(level, px, py, pz, SoundEvents.EVOKER_PREPARE_SUMMON, 1.2F, 0.7F);
            Fx.play(level, px, py, pz, Fx.sound("block.respawn_anchor.set_spawn"), 1.0F, 0.6F);
        }
        if (wave == 2) {
            for (ServerPlayer p : Fx.playersNear(level, Vec3.atCenterOf(inv.center), 96)) {
                p.displayClientMessage(Component.translatable("invasion.darkrealm.wave2").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5F, 0.6F);
            }
        }
    }

    private static EntityType<? extends Mob> pickType(ServerLevel level, int wave, int i) {
        int r = level.random.nextInt(10);
        if (i == 0) return ModEntities.SKELETON_MAGE.get();
        if (wave == 2 && i == 1) return BloodMoonHandler.active ? ModEntities.DARK_WIZARD.get() : ModEntities.DARK_KNIGHT.get();
        return r < 4 ? ModEntities.SKELETON_MAGE.get() : r < 8 ? ModEntities.DARK_SKELETON.get() : ModEntities.DARK_KNIGHT.get();
    }

    /** @return true si la invasión terminó. */
    private static boolean tickInvasion(Invasion inv) {
        inv.ticks++;
        ServerLevel level = inv.level;
        Vec3 c = Vec3.atCenterOf(inv.center);

        int alive = 0;
        for (UUID id : inv.mobs) {
            Entity en = level.getEntity(id);
            if (en != null && en.isAlive()) {
                alive++;
                if (inv.ticks % 100 == 0 && en instanceof Mob m && m.getTarget() == null) {
                    m.getNavigation().moveTo(c.x, c.y, c.z, 1.0D);
                }
            }
        }
        if (inv.ticks % 20 == 0) {
            for (ServerPlayer p : Fx.playersNear(level, c, 96)) inv.bar.addPlayer(p);
            for (ServerPlayer p : new ArrayList<>(inv.bar.getPlayers())) {
                if (p.level() != level || p.position().distanceToSqr(c) > 128 * 128) inv.bar.removePlayer(p);
            }
            if (inv.ticks % 60 == 0 && inv.ticks < 400) {
                Fx.play(level, c.x, c.y, c.z, SoundEvents.BELL_BLOCK, 2.0F, 0.7F);
            }
        }
        inv.bar.setProgress(inv.total == 0 ? 0F : alive / (float) inv.total);

        if (alive <= 1 && inv.wave == 1 && inv.ticks > 200) {
            inv.wave = 2;
            spawnWave(inv, 2);
            return false;
        }
        if (alive == 0 && inv.wave == 2) {
            victory(inv);
            return true;
        }
        if (inv.ticks > TIMEOUT) {
            for (UUID id : inv.mobs) {
                Entity en = level.getEntity(id);
                if (en != null && en.isAlive()) {
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, en.getX(), en.getY() + 1, en.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
                    en.discard();
                }
            }
            for (ServerPlayer p : Fx.playersNear(level, c, 96)) {
                p.sendSystemMessage(Component.translatable("invasion.darkrealm.failed").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            return true;
        }
        return false;
    }

    private static void victory(Invasion inv) {
        ServerLevel level = inv.level;
        Vec3 c = Vec3.atCenterOf(inv.center);
        for (ServerPlayer p : Fx.playersNear(level, c, 96)) {
            Fx.title(p, Component.translatable("invasion.darkrealm.victory_title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("invasion.darkrealm.victory_subtitle").withStyle(ChatFormatting.YELLOW), 10, 70, 20);
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1F, 1F);
            p.sendSystemMessage(Component.translatable("invasion.darkrealm.reward").withStyle(ChatFormatting.GREEN));
            PlayerMemory.add(p, PlayerMemory.DEFENDED, 1);
            PlayerMemory.add(p, PlayerMemory.HELPED, 1);
            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 24000, 0));
            ItemStack em = new ItemStack(Items.EMERALD, 6 + level.random.nextInt(7));
            if (!p.getInventory().add(em)) p.drop(em, false);
            p.giveExperiencePoints(40);
        }
        // fuegos artificiales en el cielo del reino
        for (int i = 0; i < 6; i++) {
            ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fwTag = fw.getOrCreateTagElement("Fireworks");
            ListTag explosions = new ListTag();
            CompoundTag ex = new CompoundTag();
            ex.putByte("Type", (byte) (i % 2 == 0 ? 1 : 4));
            ex.putIntArray("Colors", new int[]{0xFFD700, i % 2 == 0 ? 0xC81E1E : 0xF0F0F0});
            ex.putIntArray("FadeColors", new int[]{0xFFF4B0});
            ex.putBoolean("Trail", true);
            explosions.add(ex);
            fwTag.put("Explosions", explosions);
            fwTag.putByte("Flight", (byte) (1 + i % 2));
            double x = c.x + (level.random.nextDouble() - 0.5) * 16;
            double z = c.z + (level.random.nextDouble() - 0.5) * 16;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);
            level.addFreshEntity(new FireworkRocketEntity(level, x, y + 1, z, fw));
        }
    }

    public static void clear() {
        for (Invasion i : ACTIVE) i.bar.removeAllPlayers();
        ACTIVE.clear();
    }

    /** Para el comando de pruebas. */
    public static void forceStart(ServerPlayer p) {
        start(p.serverLevel(), p.blockPosition());
    }
}
