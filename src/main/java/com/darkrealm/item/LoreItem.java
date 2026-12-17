package com.darkrealm.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Objeto con texto de ambientación y brillo opcional. */
public class LoreItem extends Item {
    private final boolean foil;
    private final String loreKey;

    public LoreItem(Properties props, boolean foil, String loreKey) {
        super(props);
        this.foil = foil;
        this.loreKey = loreKey;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return foil || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(loreKey).withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
