package com.darkrealm.entity.ai;

import com.darkrealm.lore.DarkRealmNpc;
import com.darkrealm.lore.Dialogue;
import com.darkrealm.lore.PlayerMemory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/**
 * Muy de vez en cuando, un NPC que ve al jugador camina hacia él para saludarlo, elogiarlo o criticarlo.
 * Enfriamiento por NPC y global por jugador para que sea raro.
 */
public class ApproachPlayerGoal extends Goal {
    private static final long PLAYER_COOLDOWN = 4800L; // ~4 minutos entre visitas espontáneas a un mismo jugador
    private final PathfinderMob mob;
    private final DarkRealmNpc npc;
    private ServerPlayer target;
    private int timeout;
    private boolean done;

    public ApproachPlayerGoal(PathfinderMob mob) {
        this.mob = mob;
        this.npc = (DarkRealmNpc) mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mob.level().isClientSide || npc.brain().greetCooldown > 0 || mob.getTarget() != null) return false;
        if (mob.getRandom().nextInt(900) != 0) return false;
        Player p = mob.level().getNearestPlayer(mob, 16.0D);
        if (!(p instanceof ServerPlayer sp) || sp.isSpectator() || !mob.getSensing().hasLineOfSight(sp)) return false;
        long now = mob.level().getGameTime();
        if (now - PlayerMemory.getLong(sp, PlayerMemory.LAST_GREET) < PLAYER_COOLDOWN) return false;
        target = sp;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && timeout > 0 && target != null && target.isAlive() && mob.getTarget() == null
                && mob.distanceToSqr(target) < 30 * 30;
    }

    @Override
    public void start() {
        done = false;
        timeout = 240;
        PlayerMemory.setLong(target, PlayerMemory.LAST_GREET, mob.level().getGameTime());
        mob.getNavigation().moveTo(target, 0.7D);
    }

    @Override
    public void stop() {
        target = null;
        npc.brain().greetCooldown = 6000 + mob.getRandom().nextInt(6000);
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        timeout--;
        mob.getLookControl().setLookAt(target, 30F, 30F);
        if (mob.distanceToSqr(target) < 3.2 * 3.2) {
            mob.getNavigation().stop();
            Dialogue.approach(npc, target);
            done = true;
        } else if (mob.tickCount % 15 == 0) {
            mob.getNavigation().moveTo(target, 0.7D);
        }
    }
}
