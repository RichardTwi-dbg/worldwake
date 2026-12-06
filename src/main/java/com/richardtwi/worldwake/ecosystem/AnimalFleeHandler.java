package com.richardtwi.worldwake.ecosystem;

import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Вешает FleeDangerGoal на мирных PathfinderMob (кроме пчёл).
 */
@EventBusSubscriber(modid = "worldwake")
public final class AnimalFleeHandler {

    private AnimalFleeHandler() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof Animal animal)) return;
        if (animal instanceof Bee) return;
        if (!(animal instanceof PathfinderMob mob)) return;

        // priority 3 — выше случайного блуждания, ниже паники от игрока/хищника
        mob.goalSelector.addGoal(3, new FleeDangerGoal(mob, 1.25, 0.25f));
    }
}
