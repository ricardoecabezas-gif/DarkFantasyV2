package com.darkrealm.lore;

import com.darkrealm.Fx;
import com.darkrealm.ModEntities;
import com.darkrealm.entity.WizardEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Misiones del Mago Errante: cazar criaturas o conseguirle objetos especiales, a cambio de buenas recompensas. */
public final class Quests {

    public record Def(String id, boolean kill, String target, int count, boolean legendary, int xp,
                      Supplier<List<ItemStack>> rewards) {
        public Component targetName() {
            if (kill) {
                EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(target));
                return t != null ? t.getDescription() : Component.literal(target);
            }
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(target));
            return it != null ? new ItemStack(it).getHoverName() : Component.literal(target);
        }

        public Component objective() {
            return Component.translatable(kill ? "quest.darkrealm.objective.kill" : "quest.darkrealm.objective.fetch",
                    count, targetName());
        }
    }

    private static ItemStack of(Item i, int n) {
        return new ItemStack(i, n);
    }

    private static ItemStack book(Enchantment e, int lvl) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, lvl));
    }

    private static ItemStack named(ItemStack s, String key, ChatFormatting color) {
        s.setHoverName(Component.translatable(key).withStyle(color, ChatFormatting.BOLD));
        return s;
    }

    public static final List<Def> ALL = List.of(
            new Def("zombies", true, "minecraft:zombie", 12, false, 25,
                    () -> List.of(of(Items.DIAMOND, 2), of(Items.EMERALD, 6))),
            new Def("skeletons", true, "minecraft:skeleton", 10, false, 25, () -> {
                ItemStack bow = new ItemStack(Items.BOW);
                bow.enchant(Enchantments.POWER_ARROWS, 4);
                bow.enchant(Enchantments.UNBREAKING, 2);
                return List.of(named(bow, "item.darkrealm.reward.watcher_bow", ChatFormatting.AQUA), of(Items.EMERALD, 6));
            }),
            new Def("spiders", true, "minecraft:spider", 8, false, 20,
                    () -> List.of(of(Items.GOLDEN_APPLE, 2), PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.STRONG_HEALING),
                            PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.LONG_NIGHT_VISION))),
            new Def("dark_skeletons", true, "darkrealm:dark_skeleton", 6, false, 35,
                    () -> List.of(book(Enchantments.ALL_DAMAGE_PROTECTION, 4), of(Items.EMERALD, 10))),
            new Def("dark_knights", true, "darkrealm:dark_knight", 4, false, 45,
                    () -> List.of(of(Items.NETHERITE_SCRAP, 2), of(Items.DIAMOND, 1))),
            new Def("dark_wizards", true, "darkrealm:dark_wizard", 3, false, 50,
                    () -> List.of(of(Items.TOTEM_OF_UNDYING, 1))),
            new Def("frozen_zombies", true, "darkrealm:frozen_zombie", 8, false, 40,
                    () -> List.of(book(Enchantments.FROST_WALKER, 2), of(Items.DIAMOND, 3))),
            new Def("skeleton_mages", true, "darkrealm:skeleton_mage", 5, false, 45,
                    () -> List.of(book(Enchantments.MENDING, 1))),
            new Def("eternal_frost", false, "darkrealm:eternal_frost", 4, false, 50,
                    () -> List.of(of(Items.ENCHANTED_GOLDEN_APPLE, 1))),
            new Def("ghast_tears", false, "minecraft:ghast_tear", 2, false, 50, () -> {
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                sword.enchant(Enchantments.SHARPNESS, 4);
                sword.enchant(Enchantments.UNBREAKING, 3);
                return List.of(named(sword, "item.darkrealm.reward.wanderer_blade", ChatFormatting.LIGHT_PURPLE));
            }),
            new Def("wither_rose", false, "minecraft:wither_rose", 1, false, 40,
                    () -> List.of(book(Enchantments.MENDING, 1), of(Items.EMERALD, 6))),
            new Def("amethyst", false, "minecraft:amethyst_shard", 24, false, 30,
                    () -> List.of(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.STRONG_REGENERATION),
                            PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.STRONG_STRENGTH),
                            of(Items.EXPERIENCE_BOTTLE, 12))),
            new Def("echo_shard", false, "minecraft:echo_shard", 1, false, 60, () -> {
                ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
                chest.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
                chest.enchant(Enchantments.UNBREAKING, 3);
                return List.of(named(chest, "item.darkrealm.reward.wanderer_cuirass", ChatFormatting.LIGHT_PURPLE));
            }),
            new Def("frost_crown", false, "darkrealm:frost_crown", 1, true, 150,
                    () -> List.of(of(Items.NETHERITE_INGOT, 1), of(Items.TOTEM_OF_UNDYING, 1),
                            of(Items.ENCHANTED_GOLDEN_APPLE, 1), of(Items.EXPERIENCE_BOTTLE, 32)))
    );

    private Quests() {
    }

    public static Def byId(String id) {
        for (Def d : ALL) if (d.id().equals(id)) return d;
        return null;
    }

    public static Def active(ServerPlayer p) {
        return byId(PlayerMemory.getString(p, PlayerMemory.QUEST));
    }

    private static Component title(Def d) {
        return Component.translatable("quest.darkrealm.q." + d.id() + ".title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    private static MutableComponent rewardList(Def d) {
        MutableComponent c = Component.empty();
        List<ItemStack> rs = d.rewards().get();
        for (int i = 0; i < rs.size(); i++) {
            if (i > 0) c.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            ItemStack s = rs.get(i);
            c.append(Component.literal(s.getCount() + "x ").withStyle(ChatFormatting.GREEN)).append(s.getHoverName().copy().withStyle(ChatFormatting.GREEN));
        }
        return c;
    }

    // ------------------------------------------------------------------ menú del mago

    public static void showMenu(ServerPlayer p, WizardEntity w) {
        Dialogue.talk(w, p);
        int id = w.getId();
        Def d = active(p);
        MutableComponent row;
        if (d != null) {
            row = Dialogue.buttons(
                    Dialogue.button("quest.darkrealm.btn.trade", id, "trade", ChatFormatting.GREEN, "quest.darkrealm.hover.trade"),
                    Dialogue.button("quest.darkrealm.btn.status", id, "quest", ChatFormatting.YELLOW, "quest.darkrealm.hover.status"),
                    Dialogue.button("quest.darkrealm.btn.deliver", id, "deliver", ChatFormatting.AQUA, "quest.darkrealm.hover.deliver"),
                    Dialogue.button("quest.darkrealm.btn.abandon", id, "abandon", ChatFormatting.RED, "quest.darkrealm.hover.abandon"));
        } else {
            row = Dialogue.buttons(
                    Dialogue.button("quest.darkrealm.btn.trade", id, "trade", ChatFormatting.GREEN, "quest.darkrealm.hover.trade"),
                    Dialogue.button("quest.darkrealm.btn.quest", id, "quest", ChatFormatting.YELLOW, "quest.darkrealm.hover.quest"));
        }
        p.sendSystemMessage(row);
    }

    /** Botón [Misión]: si ya tiene una, muestra el progreso; si no, el mago ofrece una nueva. */
    public static void questButton(ServerPlayer p, WizardEntity w) {
        Def d = active(p);
        if (d != null) {
            sendStatus(p, d);
            return;
        }
        Def offer = chooseOffer(p, w.getRandom());
        PlayerMemory.setString(p, PlayerMemory.QUEST_OFFER, offer.id());
        Dialogue.say(w, p, Component.translatable("quest.darkrealm.q." + offer.id() + ".text"));
        p.sendSystemMessage(Component.literal("   ").append(title(offer)));
        p.sendSystemMessage(Component.literal("   ").append(offer.objective().copy().withStyle(ChatFormatting.YELLOW)));
        p.sendSystemMessage(Component.literal("   ").append(Component.translatable("quest.darkrealm.reward", rewardList(offer)).withStyle(ChatFormatting.GRAY)));
        p.sendSystemMessage(Dialogue.buttons(
                Dialogue.button("quest.darkrealm.btn.accept", w.getId(), "accept", ChatFormatting.GREEN, "quest.darkrealm.hover.accept"),
                Dialogue.button("quest.darkrealm.btn.decline", w.getId(), "decline", ChatFormatting.RED, "quest.darkrealm.hover.decline")));
    }

    private static Def chooseOffer(ServerPlayer p, RandomSource r) {
        String last = PlayerMemory.getString(p, PlayerMemory.LAST_QUEST);
        boolean legendaryOk = (PlayerMemory.found(p, "frozen_castle") || p.getInventory().countItem(ModEntities.FROST_CROWN.get()) > 0)
                && !PlayerMemory.flag(p, PlayerMemory.CROWN_DONE);
        if (legendaryOk && r.nextFloat() < 0.4F) return byId("frost_crown");
        List<Def> pool = new ArrayList<>();
        for (Def d : ALL) if (!d.legendary() && !d.id().equals(last)) pool.add(d);
        return pool.get(r.nextInt(pool.size()));
    }

    public static void accept(ServerPlayer p, WizardEntity w) {
        if (active(p) != null) {
            Dialogue.say(w, p, Component.translatable("quest.darkrealm.already"));
            return;
        }
        Def d = byId(PlayerMemory.getString(p, PlayerMemory.QUEST_OFFER));
        if (d == null) {
            questButton(p, w);
            return;
        }
        PlayerMemory.remove(p, PlayerMemory.QUEST_OFFER);
        PlayerMemory.setString(p, PlayerMemory.QUEST, d.id());
        PlayerMemory.setInt(p, PlayerMemory.QUEST_PROGRESS, 0);
        Dialogue.say(w, p, Dialogue.pick(w.getRandom(), "quest.darkrealm.accepted", 3));
        Fx.title(p, Component.translatable("quest.darkrealm.new").withStyle(ChatFormatting.GOLD), title(d), 8, 50, 15);
        p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1F, 0.8F);
        p.playNotifySound(Fx.sound("block.enchantment_table.use"), SoundSource.PLAYERS, 0.8F, 1.2F);
        if (w.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ENCHANT, w.getX(), w.getY() + 1.5, w.getZ(), 40, 0.5, 0.6, 0.5, 0.8);
        }
    }

    public static void decline(ServerPlayer p, WizardEntity w) {
        PlayerMemory.remove(p, PlayerMemory.QUEST_OFFER);
        Dialogue.say(w, p, Dialogue.pick(w.getRandom(), "quest.darkrealm.declined", 2));
    }

    public static void abandon(ServerPlayer p, WizardEntity w) {
        Def d = active(p);
        if (d == null) {
            if (w != null) Dialogue.say(w, p, Component.translatable("quest.darkrealm.none"));
            else p.sendSystemMessage(Component.translatable("quest.darkrealm.none").withStyle(ChatFormatting.GRAY));
            return;
        }
        PlayerMemory.remove(p, PlayerMemory.QUEST);
        PlayerMemory.remove(p, PlayerMemory.QUEST_PROGRESS);
        PlayerMemory.add(p, PlayerMemory.QUESTS_ABANDONED, 1);
        if (w != null) {
            Dialogue.say(w, p, Dialogue.pick(w.getRandom(), "quest.darkrealm.abandoned", 3));
            w.playSound(SoundEvents.ILLUSIONER_AMBIENT, 1F, 0.7F);
        } else {
            p.sendSystemMessage(Component.translatable("quest.darkrealm.abandoned_far", title(d)).withStyle(ChatFormatting.RED));
        }
        p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 0.6F);
    }

    public static void sendStatus(ServerPlayer p, Def d) {
        p.sendSystemMessage(Component.literal("   ").append(title(d)));
        if (d.kill()) {
            int prog = Math.min(d.count(), PlayerMemory.getInt(p, PlayerMemory.QUEST_PROGRESS));
            p.sendSystemMessage(Component.literal("   ").append(Component.translatable("quest.darkrealm.progress", d.targetName(), prog, d.count())
                    .withStyle(prog >= d.count() ? ChatFormatting.GREEN : ChatFormatting.YELLOW)));
        } else {
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(d.target()));
            int have = it == null ? 0 : p.getInventory().countItem(it);
            p.sendSystemMessage(Component.literal("   ").append(Component.translatable("quest.darkrealm.progress", d.targetName(), Math.min(have, d.count()), d.count())
                    .withStyle(have >= d.count() ? ChatFormatting.GREEN : ChatFormatting.YELLOW)));
        }
        p.sendSystemMessage(Component.literal("   ").append(Component.translatable("quest.darkrealm.reward", rewardList(d)).withStyle(ChatFormatting.GRAY)));
    }

    public static void deliver(ServerPlayer p, WizardEntity w) {
        Def d = active(p);
        if (d == null) {
            Dialogue.say(w, p, Component.translatable("quest.darkrealm.none"));
            return;
        }
        if (d.kill()) {
            int prog = PlayerMemory.getInt(p, PlayerMemory.QUEST_PROGRESS);
            if (prog < d.count()) {
                Dialogue.say(w, p, Component.translatable("quest.darkrealm.not_yet_kill", d.count() - prog, d.targetName()));
                return;
            }
        } else {
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(d.target()));
            if (it == null || p.getInventory().countItem(it) < d.count()) {
                Dialogue.say(w, p, Component.translatable("quest.darkrealm.not_yet_fetch", d.count(), d.targetName()));
                return;
            }
            take(p.getInventory(), it, d.count());
        }
        complete(p, w, d);
    }

    private static void take(Inventory inv, Item item, int n) {
        for (int i = 0; i < inv.getContainerSize() && n > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int t = Math.min(n, s.getCount());
                s.shrink(t);
                n -= t;
            }
        }
        inv.setChanged();
    }

    private static void complete(ServerPlayer p, WizardEntity w, Def d) {
        PlayerMemory.remove(p, PlayerMemory.QUEST);
        PlayerMemory.remove(p, PlayerMemory.QUEST_PROGRESS);
        PlayerMemory.setString(p, PlayerMemory.LAST_QUEST, d.id());
        PlayerMemory.add(p, PlayerMemory.QUESTS_DONE, 1);
        PlayerMemory.add(p, PlayerMemory.HELPED, 1);
        if (PlayerMemory.getInt(p, PlayerMemory.CRIMES) > 0) PlayerMemory.add(p, PlayerMemory.CRIMES, -1); // redención
        if (d.legendary()) PlayerMemory.setFlag(p, PlayerMemory.CROWN_DONE, true);
        w.brain().rememberHelp(p);

        for (ItemStack s : d.rewards().get()) {
            if (!p.getInventory().add(s)) p.drop(s, false);
        }
        p.giveExperiencePoints(d.xp());
        Dialogue.say(w, p, Dialogue.pick(w.getRandom(), d.legendary() ? "quest.darkrealm.thanks_legendary" : "quest.darkrealm.thanks", d.legendary() ? 1 : 3));
        Fx.title(p, Component.translatable("quest.darkrealm.done").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), title(d), 8, 60, 20);

        if (w.level() instanceof ServerLevel sl) {
            double x = w.getX(), y = w.getY(), z = w.getZ();
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 6;
                sl.sendParticles(ParticleTypes.ENCHANT, x + Math.cos(a) * 1.2, y + i * 0.09, z + Math.sin(a) * 1.2, 2, 0, 0, 0, 0.3);
            }
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 1.2, z, 60, 0.4, 0.6, 0.4, 0.35);
            sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 25, 0.4, 0.7, 0.4, 0.05);
            Fx.play(sl, x, y, z, SoundEvents.ILLUSIONER_CAST_SPELL, 1F, 1.1F);
            Fx.play(sl, x, y, z, Fx.sound("block.amethyst_block.resonate"), 1F, 1F);
        }
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    /** Llamado al matar un mob: avanza las misiones de caza. */
    public static void onKill(ServerPlayer p, LivingEntity killed) {
        Def d = active(p);
        if (d == null || !d.kill()) return;
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(killed.getType());
        if (key == null || !key.toString().equals(d.target())) return;
        int prog = PlayerMemory.add(p, PlayerMemory.QUEST_PROGRESS, 1);
        if (prog < d.count()) {
            p.displayClientMessage(Component.translatable("quest.darkrealm.progress", d.targetName(), prog, d.count()).withStyle(ChatFormatting.YELLOW), true);
            p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4F, 0.6F + prog / (float) d.count());
        } else if (prog == d.count()) {
            Fx.title(p, Component.translatable("quest.darkrealm.ready").withStyle(ChatFormatting.GREEN), title(d), 8, 50, 15);
            p.sendSystemMessage(Component.translatable("quest.darkrealm.ready_chat").withStyle(ChatFormatting.GREEN));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.2F);
        }
    }
}
