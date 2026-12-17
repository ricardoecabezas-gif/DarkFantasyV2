package com.darkrealm;

import com.darkrealm.net.BloodMoonPacket;
import com.darkrealm.net.FxPacket;
import com.darkrealm.net.ModNetwork;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Luna de sangre: aparece al azar al anochecer (como un eclipse), tiñe el cielo,
 * invoca hordas oscuras y, si Ice and Fire está instalado, dragones.
 */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID)
public class BloodMoonHandler {
    /** Probabilidad por noche (0.0 - 1.0). Sube o baja a tu gusto. */
    public static final float CHANCE_PER_NIGHT = 0.20F;
    /** Probabilidad de que la luna de sangre traiga un dragón real (si Ice and Fire está presente). */
    public static final float DRAGON_CHANCE = 0.35F;
    /** Probabilidad 50/50 de ver al dragón rojo oscuro cruzar el cielo rugiendo. */
    public static final float SKY_DRAGON_CHANCE = 0.5F;

    private static final String[] DRAGON_IDS = {
            "iceandfire:fire_dragon", "iceandfire:ice_dragon", "iceandfire:lightning_dragon"
    };

    public static boolean active = false;
    private static long lastRollDay = -1;
    private static boolean dragonSpawned = false;
    private static long skyDragonAt = -1;

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.level.isClientSide || !(e.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;

        long dayTime = level.getDayTime();
        long t = dayTime % 24000L;
        long day = dayTime / 24000L;

        if (!active) {
            if (t >= 13000 && t < 13300 && day != lastRollDay) {
                lastRollDay = day;
                if (level.random.nextFloat() < CHANCE_PER_NIGHT) start(level);
            }
            return;
        }

        if (t < 12900 || t >= 23500) {
            stop(level);
            return;
        }

        if (level.getGameTime() % 100 == 0) {
            spawnHorde(level);
        }
        if (skyDragonAt > 0 && t >= skyDragonAt) {
            skyDragonAt = -1;
            skyDragon(level);
        }
        if (!dragonSpawned && t > 14500 && level.getGameTime() % 200 == 0) {
            dragonSpawned = true;
            if (level.random.nextFloat() < DRAGON_CHANCE) spawnDragon(level);
        }
    }

    public static void start(ServerLevel level) {
        active = true;
        dragonSpawned = false;
        skyDragonAt = level.random.nextFloat() < SKY_DRAGON_CHANCE ? 14600 + level.random.nextInt(4000) : -1;
        broadcast(true);
        for (ServerPlayer p : level.players()) {
            p.sendSystemMessage(Component.translatable("event.darkrealm.blood_moon.start")
                    .withStyle(net.minecraft.ChatFormatting.DARK_RED, net.minecraft.ChatFormatting.BOLD));
            p.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.AMBIENT, 0.5F, 0.5F);
        }
    }

    public static void stop(ServerLevel level) {
        active = false;
        broadcast(false);
        for (ServerPlayer p : level.players()) {
            p.sendSystemMessage(Component.translatable("event.darkrealm.blood_moon.end")
                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
        }
    }

    /** El dragón rojo oscuro cruza el cielo y se aleja rugiendo (efecto del cliente, sincronizado para todos). */
    public static void skyDragon(ServerLevel level) {
        int seed = level.random.nextInt();
        for (ServerPlayer p : level.players()) {
            ModNetwork.sendTo(p, new FxPacket(FxPacket.SKY_DRAGON, 0F, 0F, seed));
            p.sendSystemMessage(Component.translatable("event.darkrealm.blood_moon.sky_dragon")
                    .withStyle(net.minecraft.ChatFormatting.DARK_RED, net.minecraft.ChatFormatting.ITALIC));
        }
    }

    private static void broadcast(boolean state) {
        ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new BloodMoonPacket(state));
    }

    private static void spawnHorde(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            AABB box = p.getBoundingBox().inflate(40);
            List<Monster> near = level.getEntitiesOfClass(Monster.class, box);
            if (near.size() > 14) continue;
            for (int i = 0; i < 2; i++) {
                double ang = level.random.nextDouble() * Math.PI * 2;
                double dist = 20 + level.random.nextDouble() * 14;
                BlockPos base = BlockPos.containing(p.getX() + Math.cos(ang) * dist, 0, p.getZ() + Math.sin(ang) * dist);
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
                int r = level.random.nextInt(10);
                EntityType<?> type = r < 5 ? ModEntities.DARK_SKELETON.get()
                        : r < 8 ? ModEntities.DARK_KNIGHT.get()
                        : ModEntities.DARK_WIZARD.get();
                type.spawn(level, pos, MobSpawnType.EVENT);
            }
        }
    }

    private static void spawnDragon(ServerLevel level) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;
        ServerPlayer target = players.get(level.random.nextInt(players.size()));
        for (int tries = 0; tries < 6; tries++) {
            String id = DRAGON_IDS[level.random.nextInt(DRAGON_IDS.length)];
            ResourceLocation rl = new ResourceLocation(id);
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(rl)) continue;
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rl);
            double ang = level.random.nextDouble() * Math.PI * 2;
            BlockPos base = BlockPos.containing(target.getX() + Math.cos(ang) * 50, 0, target.getZ() + Math.sin(ang) * 50);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base).above(25);
            if (type != null && type.spawn(level, pos, MobSpawnType.EVENT) != null) {
                target.sendSystemMessage(Component.translatable("event.darkrealm.blood_moon.dragon")
                        .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE, net.minecraft.ChatFormatting.BOLD));
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new BloodMoonPacket(active));
        }
    }

    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent e) {
        if (active) {
            e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
            e.getEntity().displayClientMessage(Component.translatable("event.darkrealm.blood_moon.no_sleep"), true);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("bloodmoon").requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> {
                    start(c.getSource().getServer().overworld());
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    stop(c.getSource().getServer().overworld());
                    return 1;
                }))
                .then(Commands.literal("dragon").executes(c -> {
                    skyDragon(c.getSource().getServer().overworld());
                    return 1;
                })));
    }
}
