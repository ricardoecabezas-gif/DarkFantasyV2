package com.darkrealm.entity;

import com.darkrealm.entity.ai.ApproachPlayerGoal;
import com.darkrealm.entity.ai.SocializeGoal;
import com.darkrealm.lore.DarkRealmNpc;
import com.darkrealm.lore.NpcBrain;
import com.darkrealm.lore.Quests;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/**
 * Mago Errante: comerciante pasivo que además ofrece misiones (clic derecho = menú, agachado + clic = comerciar).
 * Recuerda a quien le ayudó y a quien abandonó sus encargos.
 */
public class WizardEntity extends AbstractVillager implements DarkRealmNpc {
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(WizardEntity.class, EntityDataSerializers.INT);
    public static final int SKINS = 2;
    private final NpcBrain brain = new NpcBrain();

    public WizardEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Override
    public NpcBrain brain() {
        return brain;
    }

    @Override
    public String role() {
        return "wizard";
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SKIN, 0);
    }

    public int getSkin() {
        return this.entityData.get(SKIN);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Skin", getSkin());
        brain.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(SKIN, tag.contains("Skin") ? tag.getInt("Skin") : (this.random.nextInt(4) == 0 ? 1 : 0));
        brain.load(tag);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        if (tag == null || !tag.contains("Skin")) this.entityData.set(SKIN, this.random.nextInt(4) == 0 ? 1 : 0);
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) brain.tick(this, 20, 8);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    /** Abre el comercio (usado por el botón [Comerciar]). */
    public void openTrades(Player player) {
        if (this.isTrading() || this.getOffers().isEmpty()) return;
        this.setTradingPlayer(player);
        this.openTradingScreen(player, this.getDisplayName(), 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.7D));
        this.goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(3, new ApproachPlayerGoal(this));
        this.goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.4D));
        this.goalSelector.addGoal(4, new SocializeGoal(this));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.4D));
        this.goalSelector.addGoal(5, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.NAME_TAG) || !this.isAlive() || this.isTrading() || this.isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (hand == InteractionHand.MAIN_HAND) {
            player.awardStat(Stats.TALKED_TO_VILLAGER);
        }
        if (hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
                if (player.isShiftKeyDown()) openTrades(player);
                else Quests.showMenu(sp, this);
                this.getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private static ItemStack potion(Potion p) {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), p);
    }

    private static ItemStack splash(Potion p) {
        return PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), p);
    }

    private static ItemStack book(Enchantment e, int lvl) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, lvl));
    }

    private void add(MerchantOffers offers, ItemStack a, ItemStack result, int uses, int xp) {
        offers.add(new MerchantOffer(a, result, uses, xp, 0.05F));
    }

    private void add(MerchantOffers offers, ItemStack a, ItemStack b, ItemStack result, int uses, int xp) {
        offers.add(new MerchantOffer(a, b, result, uses, xp, 0.05F));
    }

    @Override
    protected void updateTrades() {
        MerchantOffers o = this.getOffers();
        ItemStack em = new ItemStack(Items.EMERALD);
        // Pociones
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.STRONG_HEALING), 12, 4);
        add(o, new ItemStack(Items.EMERALD, 4), potion(Potions.STRONG_REGENERATION), 10, 5);
        add(o, new ItemStack(Items.EMERALD, 5), potion(Potions.STRONG_STRENGTH), 8, 6);
        add(o, new ItemStack(Items.EMERALD, 4), potion(Potions.STRONG_SWIFTNESS), 8, 5);
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.LONG_NIGHT_VISION), 12, 3);
        add(o, new ItemStack(Items.EMERALD, 4), potion(Potions.LONG_FIRE_RESISTANCE), 10, 4);
        add(o, new ItemStack(Items.EMERALD, 5), potion(Potions.LONG_INVISIBILITY), 8, 5);
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.LONG_SLOW_FALLING), 10, 4);
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.LONG_WATER_BREATHING), 10, 3);
        add(o, new ItemStack(Items.EMERALD, 6), splash(Potions.STRONG_HARMING), 8, 6);
        add(o, new ItemStack(Items.EMERALD, 6), splash(Potions.LONG_POISON), 8, 6);
        // Objetos mágicos
        add(o, new ItemStack(Items.EMERALD, 4), new ItemStack(Items.ENDER_PEARL, 3), 8, 6);
        add(o, new ItemStack(Items.EMERALD, 8), new ItemStack(Items.EXPERIENCE_BOTTLE, 8), 8, 8);
        add(o, new ItemStack(Items.EMERALD, 10), new ItemStack(Items.GOLDEN_APPLE), 6, 8);
        add(o, new ItemStack(Items.EMERALD, 14), new ItemStack(Items.ENDER_EYE, 2), 6, 10);
        add(o, new ItemStack(Items.EMERALD, 24), new ItemStack(Items.TOTEM_OF_UNDYING), 2, 25);
        add(o, new ItemStack(Items.EMERALD, 40), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), 1, 30);
        // Libros encantados (necesitan un libro)
        add(o, new ItemStack(Items.EMERALD, 24), new ItemStack(Items.BOOK), book(Enchantments.MENDING, 1), 2, 20);
        add(o, new ItemStack(Items.EMERALD, 18), new ItemStack(Items.BOOK), book(Enchantments.UNBREAKING, 3), 3, 15);
        add(o, new ItemStack(Items.EMERALD, 20), new ItemStack(Items.BOOK), book(Enchantments.SHARPNESS, 5), 2, 15);
        add(o, new ItemStack(Items.EMERALD, 20), new ItemStack(Items.BOOK), book(Enchantments.ALL_DAMAGE_PROTECTION, 4), 2, 15);
        add(o, new ItemStack(Items.EMERALD, 16), new ItemStack(Items.BOOK), book(Enchantments.FIRE_ASPECT, 2), 3, 12);
        // Compra ingredientes mágicos
        add(o, new ItemStack(Items.AMETHYST_SHARD, 8), em.copy(), 16, 2);
        add(o, new ItemStack(Items.NETHER_WART, 12), em.copy(), 16, 2);
        add(o, new ItemStack(Items.BLAZE_ROD, 3), em.copy(), 12, 3);
        add(o, new ItemStack(Items.ROTTEN_FLESH, 32), em.copy(), 12, 1);
        add(o, new ItemStack(Items.BONE, 16), em.copy(), 12, 1);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            int xp = 3 + this.random.nextInt(4);
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5D, this.getZ(), xp));
        }
    }

    @Override
    public AgeableMob getBreedOffspring(net.minecraft.server.level.ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTrading() ? SoundEvents.ILLUSIONER_CAST_SPELL : SoundEvents.ILLUSIONER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.ILLUSIONER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ILLUSIONER_DEATH;
    }
}
