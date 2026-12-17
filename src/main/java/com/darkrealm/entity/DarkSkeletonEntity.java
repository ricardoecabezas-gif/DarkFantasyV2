package com.darkrealm.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Esqueleto oscuro: más resistente, con yelmo de hierro o netherita. */
public class DarkSkeletonEntity extends AbstractSkeleton {

    public DarkSkeletonEntity(EntityType<? extends AbstractSkeleton> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSkeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ARMOR, 7.0D);
    }

    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource rnd, net.minecraft.world.DifficultyInstance diff) {
        // arco (vanilla); sin casco para que se vea la skin
        super.populateDefaultEquipmentSlots(rnd, diff);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false; // la magia oscura los protege del sol
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.SKELETON_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.SKELETON_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SKELETON_DEATH; }

    @Override
    protected SoundEvent getStepSound() { return SoundEvents.SKELETON_STEP; }
}
