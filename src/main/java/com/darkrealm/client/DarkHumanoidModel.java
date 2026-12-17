package com.darkrealm.client;

import com.darkrealm.entity.FrostKingEntity;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Modelo de jugador (skins 64x64 con capa exterior) con poses extra:
 * brazos de zombi, arco tensado, sostener objetos y la pose de lanzamiento / trono del Rey Helado.
 */
public class DarkHumanoidModel<T extends Mob> extends PlayerModel<T> {
    public enum Style { NORMAL, ZOMBIE, ARCHER, CASTER }

    private final Style style;

    public DarkHumanoidModel(ModelPart root, boolean slim, Style style) {
        super(root, slim);
        this.style = style;
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        this.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        ItemStack main = entity.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack off = entity.getItemInHand(InteractionHand.OFF_HAND);
        HumanoidModel.ArmPose mainPose = main.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        if (style == Style.ARCHER && main.is(Items.BOW) && entity.isAggressive()) mainPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
        HumanoidModel.ArmPose offPose = off.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        if (entity.getMainArm() == HumanoidArm.RIGHT) {
            this.rightArmPose = mainPose;
            this.leftArmPose = offPose;
        } else {
            this.leftArmPose = mainPose;
            this.rightArmPose = offPose;
        }
        super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        FrostKingEntity king = entity instanceof FrostKingEntity fk ? fk : null;
        if (king != null && king.isDormant()) this.riding = true;
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        if (style == Style.ZOMBIE) {
            AnimationUtils.animateZombieArms(this.leftArm, this.rightArm, entity.isAggressive(), this.attackTime, ageInTicks);
        }
        boolean casting = (king != null && king.isCasting())
                || (style == Style.CASTER && entity.isAggressive() && entity.swingTime > 0);
        if (casting) {
            float wob = Mth.sin(ageInTicks * 0.35F) * 0.08F;
            this.rightArm.xRot = -2.7F + wob;
            this.leftArm.xRot = -2.7F - wob;
            this.rightArm.zRot = 0.35F;
            this.leftArm.zRot = -0.35F;
            this.rightArm.yRot = 0F;
            this.leftArm.yRot = 0F;
        }
        if (king != null && king.isDormant()) {
            // cabeza inclinada: dormido sobre el trono
            this.head.xRot = 0.45F;
            this.head.yRot = 0F;
            this.hat.copyFrom(this.head);
            this.rightArm.xRot = -0.55F;
            this.leftArm.xRot = -0.55F;
        }
        this.leftSleeve.copyFrom(this.leftArm);
        this.rightSleeve.copyFrom(this.rightArm);
    }
}
