package com.darkrealm.lore;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Diálogos según la hora (amanecer/día/atardecer/noche), rumores y recuerdos de las hazañas del jugador. */
public final class Dialogue {
    public enum Phase {
        DAWN("dawn"), DAY("day"), DUSK("dusk"), NIGHT("night");
        public final String key;

        Phase(String key) {
            this.key = key;
        }
    }

    /** Líneas por rol y franja horaria (dlg.darkrealm.<rol>.<franja>.<n>). */
    public static final int LINES_PER_PHASE = 4;
    public static final int RUMORS = 8;
    public static final int RUMORS_FOUND = 4;
    public static final int MEM_LINES = 3;

    private Dialogue() {
    }

    public static Phase phase(Level level) {
        long t = level.getDayTime() % 24000L;
        if (t >= 22800L || t < 1000L) return Phase.DAWN;
        if (t < 11500L) return Phase.DAY;
        if (t < 13500L) return Phase.DUSK;
        return Phase.NIGHT;
    }

    public static Component pick(RandomSource r, String prefix, int count, Object... args) {
        return Component.translatable(prefix + "." + r.nextInt(count), args);
    }

    /** Cabecera "[Nombre] " con el color del rol. */
    public static MutableComponent speaker(DarkRealmNpc npc) {
        return Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
                .append(npc.self().getDisplayName().copy().withStyle(npc.nameColor(), ChatFormatting.BOLD))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static void say(DarkRealmNpc npc, ServerPlayer p, Component line) {
        p.sendSystemMessage(speaker(npc).append(line.copy().withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC)));
        PathfinderMob m = npc.self();
        m.level().playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 0.6F,
                0.9F + m.getRandom().nextFloat() * 0.3F);
        m.getLookControl().setLookAt(p, 30F, 30F);
    }

    /** Botón de chat clicable que ejecuta /darkrealm npc <id> <accion>. */
    public static MutableComponent button(String labelKey, int npcId, String action, ChatFormatting color, String hoverKey) {
        String cmd = "/darkrealm npc " + npcId + " " + action;
        Style st = Style.EMPTY.withColor(color).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(hoverKey)));
        return Component.literal("[").append(Component.translatable(labelKey)).append("]").withStyle(st);
    }

    public static MutableComponent buttons(MutableComponent... b) {
        MutableComponent row = Component.literal("   ");
        for (int i = 0; i < b.length; i++) {
            if (i > 0) row.append(Component.literal("  "));
            row.append(b[i]);
        }
        return row;
    }

    /** Elige qué dice el NPC al hablarle: recuerdos personales > hazañas del jugador > rumores > línea de la hora. */
    public static Component chooseLine(DarkRealmNpc npc, ServerPlayer p) {
        RandomSource r = npc.self().getRandom();
        String role = npc.role();

        if (npc.brain().wasWrongedBy(p) && r.nextFloat() < 0.6F) {
            return pick(r, "mem.darkrealm.wronged_me", MEM_LINES);
        }
        if (npc.brain().wasHelpedBy(p) && r.nextFloat() < 0.5F) {
            if (role.equals("princess")) return pick(r, "flower.darkrealm.remember", 3);
            if (role.equals("wizard")) return pick(r, "mem.darkrealm.wizard_thanks", 2);
            return pick(r, "mem.darkrealm.helped_me", MEM_LINES, p.getDisplayName());
        }

        List<Component> mem = new ArrayList<>();
        if (PlayerMemory.getInt(p, PlayerMemory.BOSS_KILLS) > 0)
            mem.add(pick(r, "mem.darkrealm.boss", MEM_LINES, p.getDisplayName()));
        if (PlayerMemory.getInt(p, PlayerMemory.DEFENDED) > 0)
            mem.add(pick(r, "mem.darkrealm.defender", MEM_LINES, p.getDisplayName()));
        if (PlayerMemory.getInt(p, PlayerMemory.CRIMES) > 0)
            mem.add(pick(r, "mem.darkrealm.criminal", MEM_LINES));
        if (PlayerMemory.getInt(p, PlayerMemory.QUESTS_ABANDONED) > 0) {
            if (role.equals("wizard")) mem.add(pick(r, "mem.darkrealm.wizard_abandoned", 2));
            else mem.add(pick(r, "mem.darkrealm.abandoned", MEM_LINES));
        }
        if (PlayerMemory.getInt(p, PlayerMemory.HELPED) > 0)
            mem.add(pick(r, "mem.darkrealm.helped", MEM_LINES, p.getDisplayName()));
        if (PlayerMemory.getInt(p, PlayerMemory.FLOWERS_GIVEN) > 0 && !role.equals("princess"))
            mem.add(pick(r, "mem.darkrealm.flower_gossip", MEM_LINES));
        if (PlayerMemory.flag(p, PlayerMemory.FLOWER_REJECTED) && role.equals("princess"))
            mem.add(pick(r, "flower.darkrealm.rejected_memory", 2));
        if (PlayerMemory.found(p, "frozen_castle") && PlayerMemory.getInt(p, PlayerMemory.BOSS_KILLS) == 0)
            mem.add(pick(r, "mem.darkrealm.found_frozen", MEM_LINES));
        String last = PlayerMemory.getString(p, PlayerMemory.LAST_FOUND);
        if (!last.isEmpty() && !last.equals("frozen_castle"))
            mem.add(pick(r, "mem.darkrealm.found_any", MEM_LINES, Component.translatable("structure.darkrealm." + last)));

        if (!mem.isEmpty() && r.nextFloat() < 0.45F) return mem.get(r.nextInt(mem.size()));

        if (r.nextFloat() < 0.25F) {
            boolean knowsCastle = PlayerMemory.found(p, "frozen_castle") || PlayerMemory.getInt(p, PlayerMemory.BOSS_KILLS) > 0;
            return knowsCastle ? pick(r, "dlg.darkrealm.rumor_found", RUMORS_FOUND) : pick(r, "dlg.darkrealm.rumor", RUMORS);
        }
        return pick(r, "dlg.darkrealm." + role + "." + phase(npc.self().level()).key, LINES_PER_PHASE);
    }

    public static void talk(DarkRealmNpc npc, ServerPlayer p) {
        say(npc, p, chooseLine(npc, p));
    }

    /** Cuando un NPC se acerca por su cuenta: saluda, elogia o critica según lo que recuerda del jugador. */
    public static void approach(DarkRealmNpc npc, ServerPlayer p) {
        RandomSource r = npc.self().getRandom();
        Component line;
        boolean critique;
        boolean night = phase(p.level()) == Phase.NIGHT;
        boolean noArmor = p.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        ItemStack held = p.getMainHandItem();
        boolean weapon = held.getItem() instanceof SwordItem || held.getItem() instanceof AxeItem;

        if (PlayerMemory.getInt(p, PlayerMemory.CRIMES) > 0 || npc.brain().wasWrongedBy(p)) {
            line = pick(r, "approach.darkrealm.criminal", 3); critique = true;
        } else if (PlayerMemory.getInt(p, PlayerMemory.BOSS_KILLS) > 0 || PlayerMemory.getInt(p, PlayerMemory.DEFENDED) > 0) {
            line = pick(r, "approach.darkrealm.hero", 3, p.getDisplayName()); critique = false;
        } else if (PlayerMemory.getInt(p, PlayerMemory.QUESTS_ABANDONED) > 0 && r.nextBoolean()) {
            line = pick(r, "approach.darkrealm.abandoned", 2); critique = true;
        } else if (p.getHealth() < p.getMaxHealth() * 0.35F) {
            line = pick(r, "approach.darkrealm.hurt", 2); critique = false;
        } else if (night && noArmor) {
            line = pick(r, "approach.darkrealm.noarmor", 2); critique = true;
        } else if (weapon && npc.role().equals("knight") && r.nextBoolean()) {
            line = pick(r, "approach.darkrealm.weapon", 2); critique = true;
        } else if (r.nextFloat() < 0.3F) {
            line = pick(r, "approach.darkrealm.critique", 6); critique = true;
        } else {
            line = pick(r, "approach.darkrealm.greet", 6, p.getDisplayName()); critique = false;
        }
        say(npc, p, line);
        PathfinderMob m = npc.self();
        if (m.level() instanceof ServerLevel sl) {
            sl.sendParticles(critique ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.HAPPY_VILLAGER,
                    m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), critique ? 3 : 6, 0.3, 0.2, 0.3, 0.02);
        }
        m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }
}
