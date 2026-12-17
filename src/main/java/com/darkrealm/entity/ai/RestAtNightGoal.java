package com.darkrealm.entity.ai;

import com.darkrealm.lore.Dialogue;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** De noche los nobles se recogen cerca de su hogar y descansan (se quedan quietos un buen rato). */
public class RestAtNightGoal extends Goal {
    private final PathfinderMob mob;
    private int time;

    public RestAtNightGoal(PathfinderMob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return Dialogue.phase(mob.level()) == Dialogue.Phase.NIGHT && mob.isWithinRestriction()
                && mob.getTarget() == null && mob.getRandom().nextInt(30) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return time > 0 && Dialogue.phase(mob.level()) == Dialogue.Phase.NIGHT && mob.getLastHurtByMob() == null;
    }

    @Override
    public void start() {
        time = 300 + mob.getRandom().nextInt(500);
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        time--;
    }
}
