package com.darkrealm.lore;

import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.PathfinderMob;

/** NPC con memoria, rutinas y diálogos del reino. */
public interface DarkRealmNpc {
    NpcBrain brain();

    /** king, queen, princess, prince, knight, wizard */
    String role();

    default PathfinderMob self() {
        return (PathfinderMob) this;
    }

    default ChatFormatting nameColor() {
        return switch (role()) {
            case "knight" -> ChatFormatting.GRAY;
            case "wizard" -> ChatFormatting.LIGHT_PURPLE;
            case "princess" -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.GOLD;
        };
    }
}
