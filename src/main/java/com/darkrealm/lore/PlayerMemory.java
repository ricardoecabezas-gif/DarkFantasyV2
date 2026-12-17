package com.darkrealm.lore;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Memoria del reino sobre el jugador (sobrevive a la muerte: se guarda en PlayerPersisted).
 * Todos los habitantes comparten estos rumores: misiones, abandonos, jefes vencidos, estructuras halladas...
 */
public final class PlayerMemory {
    private static final String KEY = "darkrealm";

    // Claves usadas en todo el mod
    public static final String QUEST = "quest";
    public static final String QUEST_PROGRESS = "qprog";
    public static final String QUEST_OFFER = "qoffer";
    public static final String QUESTS_DONE = "qdone";
    public static final String QUESTS_ABANDONED = "qabandon";
    public static final String LAST_QUEST = "qlast";
    public static final String FLOWER = "flower";            // 0 nada, 1 aceptada, 2 entregada alguna vez
    public static final String FLOWER_REJECTED = "flowerRejected";
    public static final String FLOWERS_GIVEN = "flowersGiven";
    public static final String BOSS_KILLS = "frostKingKills";
    public static final String DEFENDED = "defended";
    public static final String CRIMES = "crimes";
    public static final String HELPED = "helped";
    public static final String LAST_FOUND = "lastFound";
    public static final String LAST_GREET = "lastGreet";
    public static final String LAST_INVASION = "lastInvasion";
    public static final String CROWN_DONE = "crownDone";

    private PlayerMemory() {
    }

    public static CompoundTag get(Player p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag data = persisted.getCompound(KEY);
        persisted.put(KEY, data);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
        return data;
    }

    public static int getInt(Player p, String k) {
        return get(p).getInt(k);
    }

    public static void setInt(Player p, String k, int v) {
        get(p).putInt(k, v);
    }

    public static int add(Player p, String k, int d) {
        int v = getInt(p, k) + d;
        setInt(p, k, v);
        return v;
    }

    public static long getLong(Player p, String k) {
        return get(p).getLong(k);
    }

    public static void setLong(Player p, String k, long v) {
        get(p).putLong(k, v);
    }

    public static String getString(Player p, String k) {
        return get(p).getString(k);
    }

    public static void setString(Player p, String k, String v) {
        get(p).putString(k, v);
    }

    public static boolean flag(Player p, String k) {
        return get(p).getBoolean(k);
    }

    public static void setFlag(Player p, String k, boolean v) {
        get(p).putBoolean(k, v);
    }

    public static void remove(Player p, String k) {
        get(p).remove(k);
    }

    public static boolean found(Player p, String structure) {
        return flag(p, "found_" + structure);
    }

    public static void reset(Player p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.remove(KEY);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }
}
