package com.darkrealm.entity;

import com.darkrealm.Fx;
import com.darkrealm.ModEntities;
import com.darkrealm.lore.PlayerMemory;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * El Rey Helado: jefe del Castillo de Hielo en Ruinas.
 * Duerme congelado en su trono; cuando te acercas despierta con un diálogo épico y pelea:
 * lanzas de hielo, aliento glacial, invocación de la Legión Helada (con VFX/SFX estilo anime) y fase de furia.
 */
public class FrostKingEntity extends Monster {
    public static final int DORMANT = 0, AWAKENING = 1, FIGHT = 2;
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(FrostKingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(FrostKingEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions ICE_DUST = new DustParticleOptions(new Vector3f(0.55F, 0.85F, 1.0F), 1.6F);
    private static final BlockParticleOption ICE_BLOCK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
    private static final int INTRO_LINES = 5;
    private static final int INTRO_LENGTH = 270;
    private static final String MINION_TAG = "darkrealm_frost_minion";

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.darkrealm.frost_king").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);

    private BlockPos throne;
    private float throneYaw;
    private int introTick;
    private int spikeCooldown = 80;
    private int breathCooldown = 140;
    private int summonCooldown = 60;
    private int castTicks;
    private int castType; // 1 = invocación, 2 = aliento
    private boolean enraged;
    private int thresholds; // bits: 1 = 66%, 2 = 33%
    private int idleTicks;
    private final List<Strike> strikes = new ArrayList<>();

    private record Strike(Vec3 pos, int fireAt) {
    }

    public FrostKingEntity(EntityType<? extends FrostKingEntity> type, Level level) {
        super(type, level);
        this.xpReward = 250;
        this.bossEvent.setDarkenScreen(true);
        this.bossEvent.setVisible(false);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0D)
                .add(Attributes.ATTACK_DAMAGE, 13.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true) {
            @Override
            public boolean canUse() {
                return fighting() && castTicks <= 0 && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return fighting() && castTicks <= 0 && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F) {
            @Override
            public boolean canUse() {
                return getPhase() != DORMANT && super.canUse();
            }
        });
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return fighting() && super.canUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, FrozenZombieEntity.class) {
            @Override
            public boolean canUse() {
                return fighting() && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false,
                le -> fighting()) {
            @Override
            public boolean canUse() {
                return fighting() && super.canUse();
            }
        });
    }

    // ------------------------------------------------------------------ estado sincronizado

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, DORMANT);
        this.entityData.define(CASTING, false);
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    private void setPhase(int p) {
        this.entityData.set(PHASE, p);
        this.bossEvent.setVisible(p == FIGHT);
    }

    public boolean isCasting() {
        return this.entityData.get(CASTING);
    }

    public boolean isDormant() {
        return getPhase() == DORMANT;
    }

    private boolean fighting() {
        return getPhase() == FIGHT;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase() == AWAKENING ? DORMANT : getPhase());
        tag.putBoolean("Enraged", enraged);
        tag.putInt("Thresholds", thresholds);
        if (throne != null) {
            tag.putInt("ThroneX", throne.getX());
            tag.putInt("ThroneY", throne.getY());
            tag.putInt("ThroneZ", throne.getZ());
            tag.putFloat("ThroneYaw", throneYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int ph = tag.getInt("Phase");
        setPhase(ph == AWAKENING ? DORMANT : ph);
        enraged = tag.getBoolean("Enraged");
        thresholds = tag.getInt("Thresholds");
        if (tag.contains("ThroneX")) {
            throne = new BlockPos(tag.getInt("ThroneX"), tag.getInt("ThroneY"), tag.getInt("ThroneZ"));
            throneYaw = tag.getFloat("ThroneYaw");
        }
        if (this.hasCustomName()) this.bossEvent.setName(this.getDisplayName());
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        this.setPersistenceRequired();
        return data;
    }

    // ------------------------------------------------------------------ jefe

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return fighting();
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!fighting() && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (getPhase() == DORMANT && !this.level().isClientSide && src.getEntity() instanceof ServerPlayer sp && !sp.isSpectator()) {
                startAwakening();
            }
            return false;
        }
        if (src.getEntity() instanceof FrozenZombieEntity) return false;
        return super.hurt(src, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean ok = super.doHurtTarget(target);
        if (ok && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1), this);
            le.setTicksFrozen(Math.min(le.getTicksFrozen() + 120, le.getTicksRequiredToFreeze() + 100));
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ICE_BLOCK, le.getX(), le.getY(1.0), le.getZ(), 25, 0.3, 0.4, 0.3, 0.1);
                Fx.play(sl, le.getX(), le.getY(), le.getZ(), Fx.sound("entity.player.hurt_freeze"), 1F, 0.8F);
            }
        }
        return ok;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;
        if (throne == null) {
            throne = this.blockPosition();
            throneYaw = this.getYRot();
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        switch (getPhase()) {
            case DORMANT -> tickDormant(sl);
            case AWAKENING -> tickAwakening(sl);
            default -> tickFight(sl);
        }
        tickStrikes(sl);
    }

    private void holdStill() {
        this.getNavigation().stop();
        this.setDeltaMovement(0, Math.min(0, this.getDeltaMovement().y), 0);
        this.setYRot(throneYaw);
        this.yBodyRot = throneYaw;
        this.yHeadRot = throneYaw;
    }

    // ---------------- Dormido en el trono
    private void tickDormant(ServerLevel sl) {
        holdStill();
        this.setTarget(null);
        if (this.tickCount % 4 == 0) {
            double a = this.tickCount * 0.12;
            for (int i = 0; i < 3; i++) {
                double aa = a + i * Math.PI * 2 / 3;
                sl.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(aa) * 1.3, getY() + 0.5 + (tickCount % 40) / 20.0, getZ() + Math.sin(aa) * 1.3, 1, 0, 0, 0, 0);
            }
        }
        if (this.tickCount % 10 == 0) {
            Player p = sl.getNearestPlayer(this, 13.0D);
            if (p instanceof ServerPlayer sp && !sp.isSpectator() && !sp.isCreative() && this.getSensing().hasLineOfSight(sp)) {
                startAwakening();
            }
        }
    }

    private void startAwakening() {
        if (getPhase() != DORMANT) return;
        setPhase(AWAKENING);
        introTick = 0;
        if (this.level() instanceof ServerLevel sl) {
            Fx.play(sl, getX(), getY(), getZ(), Fx.sound("block.glass.break"), 1.5F, 0.5F);
            Fx.play(sl, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F, 0.6F);
            sl.sendParticles(ICE_BLOCK, getX(), getY() + 1.2, getZ(), 80, 0.6, 0.9, 0.6, 0.15);
        }
    }

    // ---------------- Diálogo épico de despertar
    private void tickAwakening(ServerLevel sl) {
        holdStill();
        int t = introTick++;
        List<ServerPlayer> near = Fx.playersNear(sl, position(), 48);
        // remolino de nieve que crece
        double grow = Math.min(1.0, t / (double) INTRO_LENGTH);
        if (t % 2 == 0) {
            for (int i = 0; i < 4; i++) {
                double a = t * 0.2 + i * Math.PI / 2;
                double r = 3.5 - grow * 2.0;
                sl.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r, getY() + 0.2 + grow * 2.5 * ((i % 2) + 0.5), getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            sl.sendParticles(ICE_DUST, getX(), getY() + 1.4, getZ(), 2, 0.4, 0.8, 0.4, 0);
        }
        if (t % 54 == 0 && t / 54 < INTRO_LINES) {
            int line = t / 54;
            Component msg = Component.literal("").append(Component.translatable("entity.darkrealm.frost_king").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_AQUA))
                    .append(Component.translatable("boss.darkrealm.frost_king.intro." + line).withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC));
            for (ServerPlayer p : near) {
                p.sendSystemMessage(msg);
                p.displayClientMessage(Component.translatable("boss.darkrealm.frost_king.intro." + line).withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC), true);
            }
            Fx.play(sl, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_AMBIENT, 1.2F, 0.5F + line * 0.05F);
            Fx.play(sl, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.5F + line * 0.1F);
            Fx.impact(sl, position(), 30, 0.15F + line * 0.05F, 0, 10);
        }
        if (t == INTRO_LENGTH - 30) {
            Fx.play(sl, getX(), getY(), getZ(), Fx.sound("block.beacon.activate"), 2.0F, 0.5F);
            Fx.play(sl, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.6F);
        }
        if (t >= INTRO_LENGTH) {
            awaken(sl, near);
        }
    }

    private void awaken(ServerLevel sl, List<ServerPlayer> near) {
        setPhase(FIGHT);
        Vec3 c = position();
        // onda expansiva de hielo
        for (int r = 1; r <= 7; r++) {
            Fx.ring(sl, ParticleTypes.SNOWFLAKE, c.x, c.y + 0.2, c.z, r, 10 + r * 6, r * 0.3);
            Fx.ring(sl, ICE_BLOCK, c.x, c.y + 0.1, c.z, r, 8 + r * 4, r * 0.7);
        }
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        sl.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.5, c.z, 3, 0.2, 0.2, 0.2, 0);
        sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1.5, c.z, 80, 0.3, 0.3, 0.3, 0.35);
        Fx.play(sl, c.x, c.y, c.z, Fx.sound("entity.generic.explode"), 2.0F, 0.6F);
        Fx.play(sl, c.x, c.y, c.z, Fx.sound("entity.wither.spawn"), 1.6F, 1.3F);
        Fx.play(sl, c.x, c.y, c.z, Fx.sound("block.glass.break"), 2.0F, 0.6F);
        Fx.impact(sl, c, 40, 1.0F, 0xB0CFF4FF, 26);
        for (ServerPlayer p : near) {
            Fx.title(p, Component.translatable("boss.darkrealm.frost_king.awake_title").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                    Component.translatable("boss.darkrealm.frost_king.awake_subtitle").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC), 5, 60, 20);
            if (p.distanceToSqr(this) < 49) {
                Vec3 push = p.position().subtract(c).normalize().scale(1.4);
                p.setDeltaMovement(push.x, 0.55, push.z);
                p.hurtMarked = true;
            }
        }
        Player nearest = sl.getNearestPlayer(this, 40.0D);
        if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) this.setTarget(nearest);
        summonCooldown = 50;
        spikeCooldown = 120;
    }

    // ---------------- Combate
    private void tickFight(ServerLevel sl) {
        LivingEntity target = this.getTarget();
        float hp = this.getHealth() / this.getMaxHealth();

        // reiniciar si nadie pelea (vuelve al trono y se cura)
        boolean anyone = sl.getNearestPlayer(this, 40.0D) != null;
        idleTicks = anyone ? 0 : idleTicks + 1;
        if (idleTicks > 400) {
            resetToThrone(sl);
            return;
        }

        if (!enraged && hp <= 0.5F) enrage(sl);
        if ((thresholds & 1) == 0 && hp <= 0.66F) {
            thresholds |= 1;
            beginCast(1, 70);
        } else if ((thresholds & 2) == 0 && hp <= 0.33F) {
            thresholds |= 2;
            beginCast(1, 70);
        }

        if (enraged && this.tickCount % 3 == 0) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.2, getZ(), 3, 1.2, 1.0, 1.2, 0.02);
            sl.sendParticles(ICE_DUST, getX(), getY() + 0.4, getZ(), 1, 0.8, 0.1, 0.8, 0);
        }

        if (castTicks > 0) {
            tickCast(sl, target);
            return;
        }
        if (spikeCooldown > 0) spikeCooldown--;
        if (breathCooldown > 0) breathCooldown--;
        if (summonCooldown > 0) summonCooldown--;
        if (target == null || !target.isAlive()) return;

        double dist = this.distanceToSqr(target);
        if (summonCooldown <= 0) {
            beginCast(1, 70);
        } else if (breathCooldown <= 0 && dist < 9 * 9) {
            beginCast(2, 36);
        } else if (spikeCooldown <= 0) {
            castSpikes(sl);
            spikeCooldown = enraged ? 80 : 130;
        }
    }

    private void beginCast(int type, int ticks) {
        castType = type;
        castTicks = ticks;
        this.entityData.set(CASTING, true);
        this.getNavigation().stop();
        if (this.level() instanceof ServerLevel sl) {
            if (type == 1) {
                Component line = Component.translatable("boss.darkrealm.frost_king.summon." + this.random.nextInt(3));
                for (ServerPlayer p : Fx.playersNear(sl, position(), 40)) {
                    p.sendSystemMessage(Component.literal("").append(Component.translatable("entity.darkrealm.frost_king").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                            .append(Component.literal(": ").withStyle(ChatFormatting.DARK_AQUA)).append(line.copy().withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC)));
                }
                Fx.play(sl, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.5F);
                Fx.play(sl, getX(), getY(), getZ(), Fx.sound("block.beacon.power_select"), 1.5F, 0.6F);
            } else {
                Fx.play(sl, getX(), getY(), getZ(), SoundEvents.POLAR_BEAR_WARNING, 1.6F, 0.5F);
            }
        }
    }

    private void tickCast(ServerLevel sl, @Nullable LivingEntity target) {
        int t = castTicks--;
        if (castType == 1) {
            // Invocación: círculos rúnicos girando, nieve que converge y pilares de luz
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            double cx = getX(), cy = getY() + 0.15, cz = getZ();
            double spin = this.tickCount * 0.18;
            Fx.ring(sl, ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 6.0, 28, spin);
            Fx.ring(sl, ParticleTypes.SNOWFLAKE, cx, cy, cz, 4.0, 18, -spin * 1.6);
            Fx.ring(sl, ICE_DUST, cx, cy + 0.05, cz, 2.2, 12, spin * 2.4);
            for (int i = 0; i < 6; i++) {
                double a = this.random.nextDouble() * Math.PI * 2;
                double r = 7.5;
                Fx.moving(sl, ParticleTypes.SNOWFLAKE, cx + Math.cos(a) * r, cy + 1.5, cz + Math.sin(a) * r, -Math.cos(a), -0.15, -Math.sin(a), 0.35);
            }
            List<Vec3> points = summonPoints();
            double h = (70 - t) / 70.0 * 3.5;
            for (Vec3 p : points) {
                sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y + h, p.z, 2, 0.05, 0.1, 0.05, 0.0);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 0.2, p.z, 2, 0.3, 0.05, 0.3, 0.01);
            }
            if (t == 40 || t == 20) Fx.impact(sl, position(), 32, 0.25F, 0, 10);
            if (t == 12) Fx.play(sl, cx, cy, cz, Fx.sound("block.beacon.activate"), 2.0F, 1.6F);
            if (t <= 1) finishSummon(sl, points, target);
        } else {
            // Aliento glacial en cono
            if (target != null) this.getLookControl().setLookAt(target, 60F, 60F);
            this.getNavigation().stop();
            Vec3 look = Vec3.directionFromRotation(this.getXRot(), this.yHeadRot);
            Vec3 mouth = new Vec3(getX(), getEyeY() - 0.2, getZ());
            for (int i = 0; i < 8; i++) {
                Vec3 v = look.add((random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.5);
                Fx.moving(sl, ParticleTypes.SNOWFLAKE, mouth.x, mouth.y, mouth.z, v.x, v.y, v.z, 0.7);
                if (i % 3 == 0) Fx.moving(sl, ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, v.x, v.y, v.z, 0.45);
            }
            if (t % 6 == 0) {
                Fx.play(sl, mouth.x, mouth.y, mouth.z, Fx.sound("entity.player.breath"), 1.2F, 0.4F);
                Fx.play(sl, mouth.x, mouth.y, mouth.z, SoundEvents.SNOW_BREAK, 1.0F, 0.6F);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(9),
                        le -> le != this && !(le instanceof FrozenZombieEntity) && le.isAlive())) {
                    Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(mouth);
                    double len = to.length();
                    if (len < 9 && len > 0.01 && to.normalize().dot(look) > 0.8) {
                        e.hurt(this.damageSources().freeze(), enraged ? 5F : 3.5F);
                        e.setTicksFrozen(Math.min(e.getTicksFrozen() + 60, e.getTicksRequiredToFreeze() + 120));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), this);
                    }
                }
            }
            if (t <= 1) breathCooldown = enraged ? 110 : 170;
        }
        if (castTicks <= 0) {
            this.entityData.set(CASTING, false);
            if (castType == 1) summonCooldown = enraged ? 300 : 420;
        }
    }

    private List<Vec3> summonPoints() {
        List<Vec3> pts = new ArrayList<>();
        int n = enraged ? 5 : 4;
        for (int i = 0; i < n; i++) {
            double a = Math.PI / 4 + i * Math.PI * 2 / n;
            BlockPos bp = BlockPos.containing(getX() + Math.cos(a) * 4.5, getY() + 3, getZ() + Math.sin(a) * 4.5);
            int y = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
            double py = (y > getY() + 4 || y < getY() - 4) ? getY() : y;
            pts.add(new Vec3(bp.getX() + 0.5, py, bp.getZ() + 0.5));
        }
        return pts;
    }

    private void finishSummon(ServerLevel sl, List<Vec3> points, @Nullable LivingEntity target) {
        int alive = sl.getEntitiesOfClass(FrozenZombieEntity.class, this.getBoundingBox().inflate(40), m -> m.getTags().contains(MINION_TAG)).size();
        Vec3 c = position();
        sl.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.5, c.z, 2, 0, 0, 0, 0);
        Fx.impact(sl, c, 36, 0.9F, 0xA0BFE9FF, 22);
        Fx.play(sl, c.x, c.y, c.z, Fx.sound("entity.generic.explode"), 1.6F, 0.7F);
        Fx.play(sl, c.x, c.y, c.z, Fx.sound("block.glass.break"), 2.0F, 0.5F);
        Fx.play(sl, c.x, c.y, c.z, Fx.sound("entity.zombie_villager.converted"), 1.5F, 0.6F);
        for (ServerPlayer p : Fx.playersNear(sl, c, 40)) {
            Fx.title(p, Component.literal(" "), Component.translatable("boss.darkrealm.frost_king.legion").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), 2, 30, 10);
        }
        for (Vec3 p : points) {
            sl.sendParticles(ParticleTypes.FLASH, p.x, p.y + 1, p.z, 1, 0, 0, 0, 0);
            sl.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y + 0.5, p.z, 2, 0.2, 0.2, 0.2, 0);
            sl.sendParticles(ICE_BLOCK, p.x, p.y + 0.5, p.z, 40, 0.4, 0.6, 0.4, 0.2);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 1, p.z, 30, 0.3, 1.0, 0.3, 0.08);
            Fx.column(sl, ParticleTypes.END_ROD, p.x, p.y, p.z, 5.0, 14);
            if (alive >= 9) continue;
            FrozenZombieEntity z = ModEntities.FROZEN_ZOMBIE.get().create(sl);
            if (z == null) continue;
            z.moveTo(p.x, p.y, p.z, this.random.nextFloat() * 360F, 0);
            z.finalizeSpawn(sl, sl.getCurrentDifficultyAt(BlockPos.containing(p)), MobSpawnType.MOB_SUMMONED, null, null);
            z.addTag(MINION_TAG);
            z.setDeltaMovement(0, 0.45, 0);
            if (target != null) z.setTarget(target);
            sl.addFreshEntity(z);
            alive++;
        }
    }

    private void castSpikes(ServerLevel sl) {
        List<ServerPlayer> targets = new ArrayList<>();
        for (ServerPlayer p : Fx.playersNear(sl, position(), 26)) {
            if (!p.isCreative() && !p.isSpectator()) targets.add(p);
        }
        if (targets.isEmpty() && this.getTarget() != null) {
            strikes.add(new Strike(this.getTarget().position(), this.tickCount + 22));
        }
        for (ServerPlayer p : targets) {
            strikes.add(new Strike(p.position(), this.tickCount + 22));
            if (enraged) strikes.add(new Strike(p.position().add(this.random.nextGaussian() * 2.5, 0, this.random.nextGaussian() * 2.5), this.tickCount + 30));
        }
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        Fx.play(sl, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, 1.5F, 0.6F);
    }

    private void tickStrikes(ServerLevel sl) {
        if (strikes.isEmpty()) return;
        List<Strike> done = new ArrayList<>();
        for (Strike s : strikes) {
            int left = s.fireAt() - this.tickCount;
            Vec3 p = s.pos();
            if (left > 0) {
                if (left % 3 == 0) {
                    Fx.ring(sl, ParticleTypes.SNOWFLAKE, p.x, p.y + 0.1, p.z, 1.6, 12, this.tickCount * 0.3);
                    Fx.ring(sl, ICE_DUST, p.x, p.y + 0.05, p.z, 0.8, 6, -this.tickCount * 0.3);
                }
                if (left == 8) Fx.play(sl, p.x, p.y, p.z, Fx.sound("block.amethyst_block.resonate"), 1.2F, 1.8F);
                continue;
            }
            // ¡Lanza de hielo!
            Fx.column(sl, ICE_BLOCK, p.x, p.y, p.z, 3.5, 18);
            sl.sendParticles(ICE_BLOCK, p.x, p.y + 0.5, p.z, 45, 0.5, 0.8, 0.5, 0.25);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 1, p.z, 25, 0.4, 1.0, 0.4, 0.1);
            sl.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 0.2, p.z, 8, 0.4, 0.1, 0.4, 0.05);
            Fx.play(sl, p.x, p.y, p.z, Fx.sound("block.glass.break"), 1.3F, 0.7F);
            Fx.play(sl, p.x, p.y, p.z, Fx.sound("block.amethyst_cluster.break"), 1.5F, 0.6F);
            AABB box = new AABB(p.x - 1.6, p.y - 0.5, p.z - 1.6, p.x + 1.6, p.y + 3.0, p.z + 1.6);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, le -> le != this && !(le instanceof FrozenZombieEntity))) {
                if (e.hurt(this.damageSources().indirectMagic(this, this), enraged ? 12F : 9F)) {
                    e.setDeltaMovement(e.getDeltaMovement().x, 0.75, e.getDeltaMovement().z);
                    e.hurtMarked = true;
                    e.setTicksFrozen(Math.min(e.getTicksFrozen() + 100, e.getTicksRequiredToFreeze() + 100));
                    if (e instanceof ServerPlayer sp) Fx.impact(sl, sp.position(), 2, 0.6F, 0x60BFE9FF, 10);
                }
            }
            done.add(s);
        }
        strikes.removeAll(done);
    }

    private void enrage(ServerLevel sl) {
        enraged = true;
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0.33D);
        AttributeInstance dmg = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(17.0D);
        this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
        Component line = Component.translatable("boss.darkrealm.frost_king.enrage");
        for (ServerPlayer p : Fx.playersNear(sl, position(), 48)) {
            p.sendSystemMessage(Component.literal("").append(Component.translatable("entity.darkrealm.frost_king").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_AQUA)).append(line.copy().withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC)));
            Fx.title(p, Component.literal(" "), line.copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), 4, 40, 15);
        }
        Fx.impact(sl, position(), 40, 1.1F, 0xC08FB8FF, 30);
        Fx.play(sl, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, 2.0F, 0.5F);
        Fx.play(sl, getX(), getY(), getZ(), Fx.sound("entity.wither.shoot"), 1.4F, 0.5F);
        for (int r = 1; r <= 9; r++) Fx.ring(sl, ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), r, 12 + r * 5, r);
        this.heal(20F);
        beginCast(1, 70);
    }

    private void resetToThrone(ServerLevel sl) {
        idleTicks = 0;
        castTicks = 0;
        strikes.clear();
        this.entityData.set(CASTING, false);
        this.setHealth(this.getMaxHealth());
        enraged = false;
        thresholds = 0;
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0.27D);
        AttributeInstance dmg = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(13.0D);
        this.bossEvent.setColor(BossEvent.BossBarColor.BLUE);
        for (FrozenZombieEntity z : sl.getEntitiesOfClass(FrozenZombieEntity.class, this.getBoundingBox().inflate(48), m -> m.getTags().contains(MINION_TAG))) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, z.getX(), z.getY() + 1, z.getZ(), 15, 0.3, 0.6, 0.3, 0.05);
            z.discard();
        }
        if (throne != null) this.teleportTo(throne.getX() + 0.5, throne.getY(), throne.getZ() + 0.5);
        this.setTarget(null);
        setPhase(DORMANT);
        sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 40, 0.5, 1, 0.5, 0.05);
    }

    @Override
    public void die(DamageSource src) {
        if (this.level() instanceof ServerLevel sl && !this.isRemoved()) {
            Vec3 c = position();
            Component line = Component.translatable("boss.darkrealm.frost_king.death");
            List<ServerPlayer> near = Fx.playersNear(sl, c, 64);
            for (ServerPlayer p : near) {
                p.sendSystemMessage(Component.literal("").append(Component.translatable("entity.darkrealm.frost_king").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal(": ").withStyle(ChatFormatting.DARK_AQUA)).append(line.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
                Fx.title(p, Component.translatable("boss.darkrealm.frost_king.victory_title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.translatable("boss.darkrealm.frost_king.victory_subtitle").withStyle(ChatFormatting.AQUA), 10, 80, 30);
                p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
                if (!p.isSpectator()) PlayerMemory.add(p, PlayerMemory.BOSS_KILLS, 1);
            }
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 2, 0.5, 0.5, 0.5, 0);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 1.3, c.z, 200, 1.5, 1.5, 1.5, 0.15);
            sl.sendParticles(ICE_BLOCK, c.x, c.y + 1.3, c.z, 120, 0.8, 1.2, 0.8, 0.3);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 1.3, c.z, 80, 0.5, 1.0, 0.5, 0.5);
            Fx.impact(sl, c, 48, 1.2F, 0xD0FFFFFF, 34);
            Fx.play(sl, c.x, c.y, c.z, SoundEvents.ELDER_GUARDIAN_DEATH, 2.0F, 0.5F);
            Fx.play(sl, c.x, c.y, c.z, Fx.sound("block.glass.break"), 2.0F, 0.4F);
            Fx.play(sl, c.x, c.y, c.z, Fx.sound("entity.wither.death"), 1.0F, 1.6F);
            for (FrozenZombieEntity z : sl.getEntitiesOfClass(FrozenZombieEntity.class, this.getBoundingBox().inflate(48), m -> m.getTags().contains(MINION_TAG))) {
                sl.sendParticles(ICE_BLOCK, z.getX(), z.getY() + 1, z.getZ(), 20, 0.3, 0.6, 0.3, 0.1);
                z.kill();
            }
        }
        this.bossEvent.setVisible(false);
        super.die(src);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isDormant() ? null : SoundEvents.STRAY_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.STRAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STRAY_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && !isDormant() && this.random.nextInt(2) == 0) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getRandomX(0.8D), this.getRandomY(), this.getRandomZ(0.8D), 0, -0.03, 0);
        }
    }
}
