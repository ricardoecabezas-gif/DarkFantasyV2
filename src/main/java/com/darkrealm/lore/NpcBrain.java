package com.darkrealm.lore;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * "Cerebro" compartido por los NPCs: su hogar, sus rutinas según la hora y su memoria personal
 * (a quién ayudó / quién le ayudó / quién le hizo daño).
 */
public class NpcBrain {
    public BlockPos home;
    public int greetCooldown = 600;
    public int socialCooldown = 400;
    private final Set<UUID> helpedBy = new HashSet<>();
    private final Set<UUID> wrongedBy = new HashSet<>();
    private Dialogue.Phase lastPhase = null;

    /** Llamar cada tick del servidor desde el NPC. */
    public void tick(PathfinderMob mob, int dayRadius, int nightRadius) {
        if (home == null) home = mob.blockPosition();
        if (greetCooldown > 0) greetCooldown--;
        if (socialCooldown > 0) socialCooldown--;
        if (mob.tickCount % 100 == 0) {
            Dialogue.Phase ph = Dialogue.phase(mob.level());
            if (ph != lastPhase || !mob.hasRestriction()) {
                lastPhase = ph;
                int r = switch (ph) {
                    case DAWN -> Math.max(6, (dayRadius + nightRadius) / 2);
                    case DAY -> dayRadius;
                    case DUSK -> Math.max(5, nightRadius + 2);
                    case NIGHT -> nightRadius;
                };
                mob.restrictTo(home, r);
            }
        }
    }

    public boolean wasHelpedBy(Player p) {
        return helpedBy.contains(p.getUUID());
    }

    public void rememberHelp(Player p) {
        helpedBy.add(p.getUUID());
    }

    public boolean wasWrongedBy(Player p) {
        return wrongedBy.contains(p.getUUID());
    }

    public void rememberWrong(Player p) {
        wrongedBy.add(p.getUUID());
    }

    public void save(CompoundTag tag) {
        CompoundTag b = new CompoundTag();
        if (home != null) {
            b.putInt("HomeX", home.getX());
            b.putInt("HomeY", home.getY());
            b.putInt("HomeZ", home.getZ());
        }
        b.put("Helped", uuids(helpedBy));
        b.put("Wronged", uuids(wrongedBy));
        tag.put("DarkRealmBrain", b);
    }

    public void load(CompoundTag tag) {
        if (!tag.contains("DarkRealmBrain")) return;
        CompoundTag b = tag.getCompound("DarkRealmBrain");
        if (b.contains("HomeX")) home = new BlockPos(b.getInt("HomeX"), b.getInt("HomeY"), b.getInt("HomeZ"));
        read(b.getList("Helped", Tag.TAG_INT_ARRAY), helpedBy);
        read(b.getList("Wronged", Tag.TAG_INT_ARRAY), wrongedBy);
    }

    private static ListTag uuids(Set<UUID> set) {
        ListTag l = new ListTag();
        for (UUID u : set) l.add(NbtUtils.createUUID(u));
        return l;
    }

    private static void read(ListTag l, Set<UUID> into) {
        into.clear();
        for (Tag t : l) into.add(NbtUtils.loadUUID(t));
    }
}
