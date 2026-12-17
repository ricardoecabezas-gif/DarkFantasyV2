package com.darkrealm.entity;

import com.darkrealm.entity.ai.ApproachPlayerGoal;
import com.darkrealm.entity.ai.RestAtNightGoal;
import com.darkrealm.entity.ai.SocializeGoal;
import com.darkrealm.lore.DarkRealmNpc;
import com.darkrealm.lore.Dialogue;
import com.darkrealm.lore.FlowerQuest;
import com.darkrealm.lore.NpcBrain;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Realeza pasiva: 0 = rey, 1 = reina, 2 = princesa, 3 = príncipe. Cada rol tiene varias skins. */
public class RoyalNpcEntity extends PathfinderMob implements DarkRealmNpc {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(RoyalNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(RoyalNpcEntity.class, EntityDataSerializers.INT);
    public static final String[] NAMES = {"king", "queen", "princess", "prince"};
    /** Número de skins por rol (rey, reina, princesa, príncipe). */
    public static final int[] SKINS = {2, 2, 2, 2};

    private final NpcBrain brain = new NpcBrain();

    public RoyalNpcEntity(EntityType<? extends RoyalNpcEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(2, new ApproachPlayerGoal(this));
        this.goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.6D));
        this.goalSelector.addGoal(4, new RestAtNightGoal(this));
        this.goalSelector.addGoal(5, new SocializeGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.5D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) brain.tick(this, 18, 5);
    }

    @Override
    public NpcBrain brain() {
        return brain;
    }

    @Override
    public String role() {
        return NAMES[getVariant()];
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(VARIANT, 0);
        this.entityData.define(SKIN, 0);
    }

    public int getVariant() {
        return Math.floorMod(this.entityData.get(VARIANT), NAMES.length);
    }

    public void setVariant(int v) {
        this.entityData.set(VARIANT, Math.floorMod(v, NAMES.length));
    }

    public int getSkin() {
        return this.entityData.get(SKIN);
    }

    public void setSkin(int s) {
        this.entityData.set(SKIN, Math.max(0, s));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putInt("Skin", getSkin());
        brain.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        if (tag.contains("Skin")) setSkin(tag.getInt("Skin"));
        else setSkin(this.random.nextInt(SKINS[getVariant()]));
        brain.load(tag);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        if (tag == null || !tag.contains("Variant")) {
            int r = this.random.nextInt(100);
            setVariant(r < 12 ? 0 : r < 45 ? 1 : r < 80 ? 2 : 3);
        }
        if (tag == null || !tag.contains("Skin")) setSkin(this.random.nextInt(SKINS[getVariant()]));
        return data;
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.darkrealm.royal_npc." + NAMES[getVariant()]);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        boolean r = super.hurt(src, amount);
        if (r && !this.level().isClientSide && src.getEntity() instanceof Player p) brain.rememberWrong(p);
        return r;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
                ItemStack held = player.getItemInHand(hand);
                boolean handled = getVariant() == 2 && FlowerQuest.interact(this, sp, held);
                if (!handled) Dialogue.talk(this, sp);
                this.getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }
}
