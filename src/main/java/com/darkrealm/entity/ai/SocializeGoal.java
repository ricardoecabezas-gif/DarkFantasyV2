package com.darkrealm.entity.ai;

import com.darkrealm.lore.DarkRealmNpc;
import com.darkrealm.lore.Dialogue;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.List;

/** Durante el día los NPCs buscan a otro habitante, se acercan y "conversan" un rato. */
public class SocializeGoal extends Goal {
    private final PathfinderMob mob;
    private final DarkRealmNpc npc;
    private PathfinderMob partner;
    private int talkTime;
    private int timeout;

    public SocializeGoal(PathfinderMob mob) {
        this.mob = mob;
        this.npc = (DarkRealmNpc) mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.brain().socialCooldown > 0 || mob.getTarget() != null || mob.getRandom().nextInt(200) != 0) return false;
        Dialogue.Phase ph = Dialogue.phase(mob.level());
        if (ph == Dialogue.Phase.NIGHT) return false;
        List<PathfinderMob> near = mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(14),
                e -> e != mob && e instanceof DarkRealmNpc && e.isAlive() && e.getTarget() == null);
        if (near.isEmpty()) return false;
        partner = near.get(mob.getRandom().nextInt(near.size()));
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return partner != null && partner.isAlive() && timeout > 0 && (talkTime > 0 || mob.distanceToSqr(partner) > 6.0)
                && mob.getTarget() == null && mob.getLastHurtByMob() == null;
    }

    @Override
    public void start() {
        talkTime = 80 + mob.getRandom().nextInt(100);
        timeout = 400;
        mob.getNavigation().moveTo(partner, 0.6D);
    }

    @Override
    public void stop() {
        partner = null;
        npc.brain().socialCooldown = 1600 + mob.getRandom().nextInt(2400);
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        timeout--;
        mob.getLookControl().setLookAt(partner, 30F, 30F);
        if (mob.distanceToSqr(partner) > 6.0) {
            if (mob.tickCount % 20 == 0) mob.getNavigation().moveTo(partner, 0.6D);
            return;
        }
        mob.getNavigation().stop();
        partner.getLookControl().setLookAt(mob, 30F, 30F);
        talkTime--;
        if (mob.getRandom().nextInt(40) == 0) mob.swing(InteractionHand.MAIN_HAND);
        if (mob.getRandom().nextInt(60) == 0 && mob.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.NOTE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.4, mob.getZ(), 1, 0.2, 0.1, 0.2, 0.5);
        }
        if (talkTime <= 0) timeout = 0;
    }
}
