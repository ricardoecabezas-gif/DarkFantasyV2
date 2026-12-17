package com.darkrealm.entity;

import com.darkrealm.Fx;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * Mago esqueleto: no-muerto encapuchado que lanza rayos de alma.
 * El rayo viaja ~0.5 s hacia donde estaba el objetivo, así que se puede esquivar.
 */
public class SkeletonMageEntity extends Monster implements RangedAttackMob {
    private static final DustParticleOptions SOUL_DUST = new DustParticleOptions(new Vector3f(0.2F, 0.85F, 0.9F), 1.3F);
    private Vec3 boltFrom;
    private Vec3 boltTo;
    private int boltTick = -1;
    private static final int BOLT_TIME = 10;

    public SkeletonMageEntity(EntityType<? extends SkeletonMageEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 28.0D)
                .add(Attributes.ARMOR, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 45, 18.0F));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, RoyalKnightEntity.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        boltFrom = new Vec3(this.getX(), this.getEyeY() + 0.3, this.getZ());
        Vec3 lead = target.getDeltaMovement().scale(4.0);
        boltTo = new Vec3(target.getX() + lead.x, target.getY(0.5), target.getZ() + lead.z);
        boltTick = 0;
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.4F);
        this.playSound(Fx.sound("particle.soul_escape"), 1.2F, 0.8F);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel sl) {
            if (this.tickCount % 10 == 0) {
                sl.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 1.9, this.getZ(), 1, 0.25, 0.1, 0.25, 0.01);
            }
            if (boltTick >= 0 && boltFrom != null && boltTo != null) {
                boltTick++;
                double t0 = (boltTick - 1) / (double) BOLT_TIME, t1 = boltTick / (double) BOLT_TIME;
                for (int i = 0; i < 6; i++) {
                    double t = t0 + (t1 - t0) * i / 6.0;
                    Vec3 p = boltFrom.lerp(boltTo, Math.min(1, t));
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
                    sl.sendParticles(SOUL_DUST, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
                }
                if (boltTick >= BOLT_TIME) {
                    impact(sl, boltTo);
                    boltTick = -1;
                }
            }
        }
    }

    private void impact(ServerLevel sl, Vec3 at) {
        sl.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 14, 0.3, 0.3, 0.3, 0.06);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.04);
        Fx.play(sl, at.x, at.y, at.z, Fx.sound("block.sculk_shrieker.break"), 0.8F, 1.6F);
        List<LivingEntity> hit = sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.4),
                e -> e != this && e.isAlive() && e.getMobType() != MobType.UNDEAD);
        for (LivingEntity e : hit) {
            if (e.hurt(this.damageSources().indirectMagic(this, this), 6.0F)) {
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), this);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + this.random.nextFloat() * 0.2F;
    }
}
