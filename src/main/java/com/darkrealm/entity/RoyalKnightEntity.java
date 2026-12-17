package com.darkrealm.entity;

import com.darkrealm.entity.ai.ApproachPlayerGoal;
import com.darkrealm.entity.ai.SocializeGoal;
import com.darkrealm.lore.DarkRealmNpc;
import com.darkrealm.lore.Dialogue;
import com.darkrealm.lore.NpcBrain;
import com.darkrealm.lore.PlayerMemory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Caballero del reino: protege a los aldeanos y ataca monstruos; solo se defiende del jugador,
 * salvo que sea un proscrito (3+ crímenes contra el reino). Patrulla más de noche.
 */
public class RoyalKnightEntity extends PathfinderMob implements DarkRealmNpc {
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(RoyalKnightEntity.class, EntityDataSerializers.INT);
    public static final int SKINS = 2;
    private final NpcBrain brain = new NpcBrain();

    public RoyalKnightEntity(EntityType<? extends RoyalKnightEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, false));
        this.goalSelector.addGoal(3, new ApproachPlayerGoal(this));
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.7D));
        this.goalSelector.addGoal(5, new SocializeGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                le -> le instanceof Enemy && !(le instanceof Creeper)));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                le -> le instanceof Player p && !p.isCreative() && PlayerMemory.getInt(p, PlayerMemory.CRIMES) >= 3));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // de día guardan su zona; de noche patrullan un radio mayor
        if (!this.level().isClientSide) brain.tick(this, 16, 22);
    }

    @Override
    public NpcBrain brain() {
        return brain;
    }

    @Override
    public String role() {
        return "knight";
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
        this.entityData.set(SKIN, tag.contains("Skin") ? tag.getInt("Skin") : this.random.nextInt(SKINS));
        brain.load(tag);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        if (tag == null || !tag.contains("Skin")) this.entityData.set(SKIN, this.random.nextInt(SKINS));
        // La armadura ya está en la skin: solo llevan el arma (su defensa viene del atributo ARMOR)
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(this.random.nextInt(4) == 0 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
        if (this.random.nextInt(3) == 0) this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.05F);
        return data;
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
                Dialogue.talk(this, sp);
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
