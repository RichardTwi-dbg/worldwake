package com.richardtwi.worldwake.ecosystem;

import com.richardtwi.worldwake.memory.ActivityCenter;
import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Pathfinding-flee от самого опасного activity center в регионе.
 */
public class FleeDangerGoal extends Goal {

    private final PathfinderMob mob;
    private final double speed;
    private final float minPressure;
    private Vec3 wanted;
    private int cooldown;

    public FleeDangerGoal(PathfinderMob mob, double speed, float minPressure) {
        this.mob = mob;
        this.speed = speed;
        this.minPressure = minPressure;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        if (!(mob.level() instanceof ServerLevel level)) return false;

        RegionManager mgr = RegionManager.of(level);
        RegionalData data = mgr.get(mgr.regionAt(mob.blockPosition())).orElse(null);
        if (data == null || data.isProtected() || data.centerCount() == 0) return false;

        float pressure = data.getDisturbance() * 0.5f + data.getAnomalyActivity() * 0.5f;
        if (pressure < minPressure) return false;

        ActivityCenter worst = null;
        float best = 0f;
        int cx = mob.blockPosition().getX() >> 4;
        int cz = mob.blockPosition().getZ() >> 4;
        for (ActivityCenter c : data.getCenters()) {
            float infl = c.influenceAtChunk(cx, cz, RegionalData.DEFAULT_INFLUENCE_RADIUS_CHUNKS);
            if (infl > best) {
                best = infl;
                worst = c;
            }
        }
        if (worst == null || best < 0.12f) return false;

        // точка «от центра»
        Vec3 from = new Vec3(worst.blockCenterX() + 0.5, mob.getY(), worst.blockCenterZ() + 0.5);
        Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, from);
        if (away == null) {
            // fallback: направление от центра
            Vec3 mobPos = mob.position();
            Vec3 dir = mobPos.subtract(from).normalize();
            away = mobPos.add(dir.scale(12));
        }
        this.wanted = away;
        return true;
    }

    @Override
    public void start() {
        if (wanted != null) {
            mob.getNavigation().moveTo(wanted.x, wanted.y, wanted.z, speed);
        }
        cooldown = 40 + mob.getRandom().nextInt(40);
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone();
    }

    @Override
    public void stop() {
        wanted = null;
        mob.getNavigation().stop();
    }
}
