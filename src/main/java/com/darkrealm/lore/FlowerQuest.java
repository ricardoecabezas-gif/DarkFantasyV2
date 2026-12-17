package com.darkrealm.lore;

import com.darkrealm.Fx;
import com.darkrealm.entity.RoyalNpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Misión de la princesa: llevarle una flor azul (aciano u orquídea azul).
 * A cambio dice algo bonito o profundo, te bendice y lo recuerda para siempre.
 */
public final class FlowerQuest {
    private FlowerQuest() {
    }

    public static boolean isBlueFlower(ItemStack s) {
        return s.is(Items.CORNFLOWER) || s.is(Items.BLUE_ORCHID);
    }

    /** Devuelve true si la princesa gestionó la interacción. */
    public static boolean interact(RoyalNpcEntity princess, ServerPlayer p, ItemStack held) {
        if (isBlueFlower(held) && !princess.brain().wasHelpedBy(p)) {
            deliver(princess, p, held);
            return true;
        }
        int state = PlayerMemory.getInt(p, PlayerMemory.FLOWER);
        if (state == 1 && !princess.brain().wasHelpedBy(p) && princess.getRandom().nextFloat() < 0.5F) {
            Dialogue.say(princess, p, Dialogue.pick(princess.getRandom(), "flower.darkrealm.remind", 2));
            return true;
        }
        boolean rejected = PlayerMemory.flag(p, PlayerMemory.FLOWER_REJECTED);
        if (state == 0 && !princess.brain().wasHelpedBy(p) && (!rejected || princess.getRandom().nextFloat() < 0.25F)
                && princess.getRandom().nextFloat() < 0.6F) {
            ask(princess, p);
            return true;
        }
        return false;
    }

    public static void ask(RoyalNpcEntity princess, ServerPlayer p) {
        Dialogue.say(princess, p, Dialogue.pick(princess.getRandom(), "flower.darkrealm.ask", 3));
        p.sendSystemMessage(Dialogue.buttons(
                Dialogue.button("flower.darkrealm.btn.yes", princess.getId(), "flower_yes", ChatFormatting.LIGHT_PURPLE, "flower.darkrealm.hover.yes"),
                Dialogue.button("flower.darkrealm.btn.no", princess.getId(), "flower_no", ChatFormatting.GRAY, "flower.darkrealm.hover.no")));
    }

    public static void accept(RoyalNpcEntity princess, ServerPlayer p) {
        if (PlayerMemory.getInt(p, PlayerMemory.FLOWER) == 0) PlayerMemory.setInt(p, PlayerMemory.FLOWER, 1);
        PlayerMemory.setFlag(p, PlayerMemory.FLOWER_REJECTED, false);
        Dialogue.say(princess, p, Dialogue.pick(princess.getRandom(), "flower.darkrealm.accept", 2));
        Fx.title(p, Component.translatable("quest.darkrealm.new").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("flower.darkrealm.title").withStyle(ChatFormatting.LIGHT_PURPLE), 8, 50, 15);
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1F, 1.4F);
    }

    public static void decline(RoyalNpcEntity princess, ServerPlayer p) {
        PlayerMemory.setFlag(p, PlayerMemory.FLOWER_REJECTED, true);
        princess.brain().rememberWrong(p);
        Dialogue.say(princess, p, Dialogue.pick(princess.getRandom(), "flower.darkrealm.reject", 2));
    }

    public static void deliver(RoyalNpcEntity princess, ServerPlayer p, ItemStack held) {
        boolean first = PlayerMemory.getInt(p, PlayerMemory.FLOWER) != 2;
        boolean accepted = PlayerMemory.getInt(p, PlayerMemory.FLOWER) == 1;
        if (!p.getAbilities().instabuild) held.shrink(1);
        PlayerMemory.setInt(p, PlayerMemory.FLOWER, 2);
        PlayerMemory.add(p, PlayerMemory.FLOWERS_GIVEN, 1);
        PlayerMemory.add(p, PlayerMemory.HELPED, 1);
        PlayerMemory.setFlag(p, PlayerMemory.FLOWER_REJECTED, false);
        princess.brain().rememberHelp(p);

        // Algo bonito o profundo, como si el tiempo se detuviera un instante
        Component line = Dialogue.pick(princess.getRandom(), "flower.darkrealm.thanks", 6);
        p.sendSystemMessage(Dialogue.speaker(princess).append(line.copy().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)));
        Fx.title(p, Component.literal(" "), line.copy().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC), 15, 90, 30);
        princess.getLookControl().setLookAt(p, 30F, 30F);

        if (princess.level() instanceof ServerLevel sl) {
            double x = princess.getX(), y = princess.getY(), z = princess.getZ();
            for (int i = 0; i < 40; i++) {
                double a = i * 0.45;
                double r = 1.1 - i * 0.015;
                sl.sendParticles(ParticleTypes.CHERRY_LEAVES, x + Math.cos(a) * r, y + i * 0.06, z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                if (i % 4 == 0) sl.sendParticles(ParticleTypes.END_ROD, x + Math.cos(a + Math.PI) * r, y + i * 0.06, z + Math.sin(a + Math.PI) * r, 1, 0, 0.01, 0, 0.01);
            }
            sl.sendParticles(ParticleTypes.HEART, x, y + 2.1, z, 7, 0.4, 0.2, 0.4, 0.1);
            sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.9, p.getZ(), 3, 0.3, 0.2, 0.3, 0.1);
            Fx.play(sl, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.9F);
            Fx.play(sl, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.35F);
            Fx.play(sl, x, y, z, Fx.sound("block.note_block.chime"), 0.8F, 1.2F);
            Fx.play(sl, x, y, z, Fx.sound("block.note_block.bell"), 0.6F, 0.8F);
        }

        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        p.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 0));
        p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, first ? 12000 : 6000, 0));
        ItemStack gift = new ItemStack(Items.GOLDEN_APPLE, first ? 2 : 1);
        if (!p.getInventory().add(gift)) p.drop(gift, false);
        if (first) {
            ItemStack em = new ItemStack(Items.EMERALD, accepted ? 8 : 5);
            if (!p.getInventory().add(em)) p.drop(em, false);
            p.giveExperiencePoints(accepted ? 40 : 20);
            p.sendSystemMessage(Component.translatable("flower.darkrealm.reward").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.4F);
    }
}
