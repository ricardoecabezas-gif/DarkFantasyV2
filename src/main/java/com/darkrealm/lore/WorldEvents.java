package com.darkrealm.lore;

import com.darkrealm.BloodMoonHandler;
import com.darkrealm.DarkRealm;
import com.darkrealm.Fx;
import com.darkrealm.entity.*;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos del mundo: memoria de las acciones del jugador (muertes, crímenes, descubrimientos),
 * y el comando /darkrealm que usan los botones de diálogo.
 */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID)
public final class WorldEvents {
    /** Estructuras que, al descubrirlas, cambian lo que dicen los NPCs. */
    private static final String[] DISCOVERABLE = {"frozen_castle", "castle", "chapel", "watchtower", "wizard_tower"};
    private static final String[] LEGENDARY = {"frozen_castle"};

    private WorldEvents() {
    }

    // ------------------------------------------------------------------ muertes

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.level().isClientSide) return;
        Entity src = e.getSource().getEntity();
        if (!(src instanceof ServerPlayer p)) return;

        Quests.onKill(p, dead);

        if (dead instanceof RoyalNpcEntity || dead instanceof RoyalKnightEntity || dead instanceof WizardEntity) {
            int crimes = PlayerMemory.add(p, PlayerMemory.CRIMES, 1);
            if (crimes == 3) {
                p.sendSystemMessage(Component.translatable("crime.darkrealm.outlaw").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.5F, 0.5F);
            } else if (crimes < 3) {
                p.displayClientMessage(Component.translatable("crime.darkrealm.warning").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    // ------------------------------------------------------------------ descubrimientos

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 0) return;
        ServerLevel level = p.serverLevel();
        for (String id : DISCOVERABLE) {
            if (PlayerMemory.found(p, id)) continue;
            ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(DarkRealm.MODID, id));
            if (!level.structureManager().getStructureWithPieceAt(p.blockPosition(), key).isValid()) continue;
            PlayerMemory.setFlag(p, "found_" + id, true);
            PlayerMemory.setString(p, PlayerMemory.LAST_FOUND, id);
            Component name = Component.translatable("structure.darkrealm." + id);
            boolean legendary = false;
            for (String l : LEGENDARY) if (l.equals(id)) legendary = true;
            if (legendary) {
                Fx.title(p, name.copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                        Component.translatable("discover.darkrealm.legendary").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC), 15, 80, 30);
                p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 0.7F);
                p.playNotifySound(SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.AMBIENT, 0.6F, 0.5F);
            } else {
                p.displayClientMessage(Component.translatable("discover.darkrealm.found", name).withStyle(ChatFormatting.GOLD), true);
                p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1F, 0.8F);
            }
            break;
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent e) {
        InvasionManager.clear();
        BloodMoonHandler.active = false;
    }

    // ------------------------------------------------------------------ comandos

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("darkrealm")
                .then(Commands.literal("npc")
                        .then(Commands.argument("id", IntegerArgumentType.integer())
                                .then(Commands.argument("action", StringArgumentType.word())
                                        .executes(c -> npcAction(c.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(c, "id"), StringArgumentType.getString(c, "action"))))))
                .then(Commands.literal("quest")
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            Quests.Def q = Quests.active(p);
                            if (q == null) p.sendSystemMessage(Component.translatable("quest.darkrealm.none").withStyle(ChatFormatting.GRAY));
                            else Quests.sendStatus(p, q);
                            return 1;
                        })
                        .then(Commands.literal("abandon").executes(c -> {
                            Quests.abandon(c.getSource().getPlayerOrException(), null);
                            return 1;
                        })))
                .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("invasion").executes(c -> {
                            InvasionManager.forceStart(c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("dragon").executes(c -> {
                            BloodMoonHandler.skyDragon(c.getSource().getServer().overworld());
                            return 1;
                        }))
                        .then(Commands.literal("memory").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            p.sendSystemMessage(Component.literal(PlayerMemory.get(p).toString()).withStyle(ChatFormatting.GRAY));
                            return 1;
                        }))
                        .then(Commands.literal("reset").executes(c -> {
                            PlayerMemory.reset(c.getSource().getPlayerOrException());
                            c.getSource().sendSuccess(() -> Component.literal("Dark Realm: memoria reiniciada"), false);
                            return 1;
                        }))));
    }

    private static int npcAction(ServerPlayer p, int id, String action) {
        Entity en = p.level().getEntity(id);
        if (en == null || !en.isAlive() || en.distanceToSqr(p) > 10 * 10) {
            p.displayClientMessage(Component.translatable("quest.darkrealm.too_far").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        if (en instanceof WizardEntity w) {
            switch (action) {
                case "trade" -> w.openTrades(p);
                case "quest" -> Quests.questButton(p, w);
                case "accept" -> Quests.accept(p, w);
                case "decline" -> Quests.decline(p, w);
                case "deliver" -> Quests.deliver(p, w);
                case "abandon" -> Quests.abandon(p, w);
                default -> {
                    return 0;
                }
            }
            return 1;
        }
        if (en instanceof RoyalNpcEntity r && r.getVariant() == 2) {
            switch (action) {
                case "flower_yes" -> FlowerQuest.accept(r, p);
                case "flower_no" -> FlowerQuest.decline(r, p);
                default -> {
                    return 0;
                }
            }
            return 1;
        }
        return 0;
    }
}
