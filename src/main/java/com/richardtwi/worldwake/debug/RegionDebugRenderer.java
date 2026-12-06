package com.richardtwi.worldwake.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.richardtwi.worldwake.core.WorldWakeConstants;
import com.richardtwi.worldwake.memory.ActivityCenter;
import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = "worldwake", value = Dist.CLIENT)
public final class RegionDebugRenderer {

    private RegionDebugRenderer() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!DebugState.isEnabled()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        BlockPos playerPos = mc.player.blockPosition();
        RegionId playerRegion = RegionId.fromBlockPos(mc.level.dimension(), playerPos);
        int range = DebugState.getViewRangeRegions();
        int size = WorldWakeConstants.REGION_SIZE_BLOCKS;

        DebugState.Mode mode = DebugState.getMode();
        boolean drawBounds = mode == DebugState.Mode.BOUNDARIES || mode == DebugState.Mode.BOTH;
        boolean drawPoints = mode == DebugState.Mode.POINTS || mode == DebugState.Mode.BOTH;
        boolean drawMap = mode == DebugState.Mode.MAP || mode == DebugState.Mode.BOTH;

        float alpha = DebugState.getOpacity();
        float yBase = DebugState.resolveDrawY(mc.player.getY());
        float yTop = yBase + DebugState.getPillarHeight();

        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                int rx = playerRegion.regionX() + dx;
                int rz = playerRegion.regionZ() + dz;
                RegionId id = new RegionId(mc.level.dimension(), rx, rz);

                int minX = id.minBlockX();
                int minZ = id.minBlockZ();
                int maxX = id.maxBlockX();
                int maxZ = id.maxBlockZ();

                boolean isPlayerRegion = (dx == 0 && dz == 0);
                ClientRegionCache.Snapshot snap = ClientRegionCache.get(id);

                if (drawBounds) {
                    float r = isPlayerRegion ? 0.2f : 0.15f;
                    float g = isPlayerRegion ? 0.9f : 0.45f;
                    float b = isPlayerRegion ? 0.3f : 0.85f;
                    float a = isPlayerRegion ? alpha : alpha * 0.55f;

                    // нижний контур — на fixedY, не следует за игроком
                    line(lines, pose, minX, yBase, minZ, maxX, yBase, minZ, r, g, b, a);
                    line(lines, pose, maxX, yBase, minZ, maxX, yBase, maxZ, r, g, b, a);
                    line(lines, pose, maxX, yBase, maxZ, minX, yBase, maxZ, r, g, b, a);
                    line(lines, pose, minX, yBase, maxZ, minX, yBase, minZ, r, g, b, a);

                    line(lines, pose, minX, yBase, minZ, minX, yTop, minZ, r, g, b, a * 0.7f);
                    line(lines, pose, maxX, yBase, minZ, maxX, yTop, minZ, r, g, b, a * 0.7f);
                    line(lines, pose, maxX, yBase, maxZ, maxX, yTop, maxZ, r, g, b, a * 0.7f);
                    line(lines, pose, minX, yBase, maxZ, minX, yTop, maxZ, r, g, b, a * 0.7f);

                    line(lines, pose, minX, yTop, minZ, maxX, yTop, minZ, r, g, b, a * 0.4f);
                    line(lines, pose, maxX, yTop, minZ, maxX, yTop, maxZ, r, g, b, a * 0.4f);
                    line(lines, pose, maxX, yTop, maxZ, minX, yTop, maxZ, r, g, b, a * 0.4f);
                    line(lines, pose, minX, yTop, maxZ, minX, yTop, minZ, r, g, b, a * 0.4f);
                }

                if (drawMap && snap != null) {
                    drawChunkHeatMap(lines, pose, id, snap, yBase + 0.05f, alpha);
                } else if (drawMap) {
                    // пустой регион — лёгкая сетка чанков
                    drawEmptyChunkGrid(lines, pose, minX, minZ, maxX, maxZ, yBase + 0.05f, alpha * 0.25f);
                }

                if (drawPoints) {
                    // слабый маркер геометрического центра региона
                    float cx = minX + size * 0.5f;
                    float cz = minZ + size * 0.5f;
                    float cy = yBase + 1.0f;
                    float s = 0.8f;
                    line(lines, pose, cx - s, cy, cz, cx + s, cy, cz, 0.5f, 0.5f, 0.5f, alpha * 0.35f);
                    line(lines, pose, cx, cy, cz - s, cx, cy, cz + s, 0.5f, 0.5f, 0.5f, alpha * 0.35f);

                    if (snap != null) {
                        for (ActivityCenter center : snap.centers) {
                            float px = center.blockCenterX();
                            float pz = center.blockCenterZ();
                            float py = yBase + 1.5f;
                            float str = center.strength();

                            float pr = 0.9f + 0.1f * str;
                            float pg = 0.85f * (1f - str);
                            float pb = 0.1f;
                            float pa = alpha * (0.4f + 0.6f * str);

                            float arm = 0.8f + 1.5f * str;
                            float height = 1.5f + 4f * str;

                            line(lines, pose, px - arm, py, pz, px + arm, py, pz, pr, pg, pb, pa);
                            line(lines, pose, px, py, pz - arm, px, py, pz + arm, pr, pg, pb, pa);
                            line(lines, pose, px, py - 0.5f, pz, px, py + height, pz, pr, pg, pb, pa);

                            float ring = 2f + 6f * str;
                            line(lines, pose, px - ring, py, pz - ring, px + ring, py, pz - ring, pr, pg, pb, pa * 0.6f);
                            line(lines, pose, px + ring, py, pz - ring, px + ring, py, pz + ring, pr, pg, pb, pa * 0.6f);
                            line(lines, pose, px + ring, py, pz + ring, px - ring, py, pz + ring, pr, pg, pb, pa * 0.6f);
                            line(lines, pose, px - ring, py, pz + ring, px - ring, py, pz - ring, pr, pg, pb, pa * 0.6f);
                        }
                    }
                }
            }
        }

        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    /**
     * Heat-карта: каждый чанк региона — квадрат 16×16.
     * Цвет = stacked influence centers (0 → холодный, 1 → горячий).
     * Влияние НЕ берётся из соседних регионов — только centers этого региона.
     */
    private static void drawChunkHeatMap(VertexConsumer lines, PoseStack pose,
                                         RegionId id, ClientRegionCache.Snapshot snap,
                                         float y, float alpha) {
        int minX = id.minBlockX();
        int minZ = id.minBlockZ();
        int chunks = WorldWakeConstants.REGION_SIZE_BLOCKS / 16; // 16

        for (int cz = 0; cz < chunks; cz++) {
            for (int cx = 0; cx < chunks; cx++) {
                int chunkX = (minX >> 4) + cx;
                int chunkZ = (minZ >> 4) + cz;

                float influence = stackedInfluence(snap, chunkX, chunkZ);
                if (influence < 0.02f) {
                    // почти пусто — тонкая сетка
                    int x0 = (chunkX << 4);
                    int z0 = (chunkZ << 4);
                    int x1 = x0 + 16;
                    int z1 = z0 + 16;
                    float a = alpha * 0.12f;
                    line(lines, pose, x0, y, z0, x1, y, z0, 0.3f, 0.3f, 0.35f, a);
                    line(lines, pose, x0, y, z0, x0, y, z1, 0.3f, 0.3f, 0.35f, a);
                    continue;
                }

                int x0 = chunkX << 4;
                int z0 = chunkZ << 4;
                int x1 = x0 + 16;
                int z1 = z0 + 16;

                // gradient: low=blue/cyan, mid=yellow, high=red
                float r, g, b;
                if (influence < 0.5f) {
                    float t = influence * 2f;
                    r = 0.1f + 0.8f * t;
                    g = 0.5f + 0.4f * t;
                    b = 0.9f - 0.7f * t;
                } else {
                    float t = (influence - 0.5f) * 2f;
                    r = 0.9f + 0.1f * t;
                    g = 0.9f - 0.75f * t;
                    b = 0.2f - 0.15f * t;
                }
                float a = alpha * (0.25f + 0.6f * influence);

                // контур чанка
                line(lines, pose, x0, y, z0, x1, y, z0, r, g, b, a);
                line(lines, pose, x1, y, z0, x1, y, z1, r, g, b, a);
                line(lines, pose, x1, y, z1, x0, y, z1, r, g, b, a);
                line(lines, pose, x0, y, z1, x0, y, z0, r, g, b, a);

                // крест внутри для читаемости
                if (influence > 0.15f) {
                    float mx = x0 + 8f;
                    float mz = z0 + 8f;
                    float arm = 3f + 4f * influence;
                    line(lines, pose, mx - arm, y, mz, mx + arm, y, mz, r, g, b, a * 0.8f);
                    line(lines, pose, mx, y, mz - arm, mx, y, mz + arm, r, g, b, a * 0.8f);
                }
            }
        }
    }

    private static float stackedInfluence(ClientRegionCache.Snapshot snap, int chunkX, int chunkZ) {
        float sum = 0f;
        for (ActivityCenter c : snap.centers) {
            sum += c.influenceAtChunk(chunkX, chunkZ, RegionalData.DEFAULT_INFLUENCE_RADIUS_CHUNKS);
        }
        return sum < 0f ? 0f : (sum > 1f ? 1f : sum);
    }

    private static void drawEmptyChunkGrid(VertexConsumer lines, PoseStack pose,
                                           int minX, int minZ, int maxX, int maxZ,
                                           float y, float a) {
        // редкая сетка каждые 16 блоков
        for (int x = minX; x <= maxX; x += 16) {
            line(lines, pose, x, y, minZ, x, y, maxZ, 0.25f, 0.25f, 0.3f, a);
        }
        for (int z = minZ; z <= maxZ; z += 16) {
            line(lines, pose, minX, y, z, maxX, y, z, 0.25f, 0.25f, 0.3f, a);
        }
    }

    private static void line(VertexConsumer vc, PoseStack pose,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        Matrix4f mat = pose.last().pose();
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return;
        float nx = dx / len, ny = dy / len, nz = dz / len;

        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setNormal(pose.last(), nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setNormal(pose.last(), nx, ny, nz);
    }
}
