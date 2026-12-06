package com.richardtwi.worldwake.debug;

import com.richardtwi.worldwake.memory.ActivityCenter;
import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = "worldwake", value = Dist.CLIENT)
public final class RegionMapOverlay {

    public enum HeatParam {
        INFLUENCE,
        DISTURBANCE,
        PLAYER_ACTIVITY,
        ANOMALY
    }

    private static boolean visible = true;
    private static HeatParam param = HeatParam.INFLUENCE;
    private static int mapRegions = 3;
    private static int cellSize = 10;

    private RegionMapOverlay() {}

    public static void setVisible(boolean v) { visible = v; }
    public static boolean isVisible() { return visible; }
    public static void setParam(HeatParam p) { param = p; }
    public static HeatParam getParam() { return param; }
    public static void cycleParam() {
        HeatParam[] vals = HeatParam.values();
        param = vals[(param.ordinal() + 1) % vals.length];
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (!visible || !DebugState.isEnabled()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        GuiGraphics g = event.getGuiGraphics();
        BlockPos pos = mc.player.blockPosition();
        RegionId here = RegionId.fromBlockPos(mc.level.dimension(), pos);
        ClientRegionCache.Snapshot snap = ClientRegionCache.get(here);

        int radius = mapRegions;
        int n = radius * 2 + 1;
        int mapW = n * cellSize;
        int mapH = n * cellSize;

        int screenW = mc.getWindow().getGuiScaledWidth();
        int x0 = screenW - mapW - 8;
        int y0 = 8;

        // --- map background ---
        g.fill(x0 - 2, y0 - 2, x0 + mapW + 2, y0 + mapH + 2, 0xC0101018);

        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                RegionId id = new RegionId(here.dimension(), here.regionX() + dx, here.regionZ() + dz);
                int px = x0 + (dx + radius) * cellSize;
                int py = y0 + (dz + radius) * cellSize;

                float heat = sampleHeat(id, pos, dx == 0 && dz == 0);
                int color = heatToColor(heat);
                g.fill(px, py, px + cellSize - 1, py + cellSize - 1, color);

                if (dx == 0 && dz == 0) {
                    g.fill(px, py, px + cellSize - 1, py + 1, 0xFFFFFFFF);
                    g.fill(px, py + cellSize - 2, px + cellSize - 1, py + cellSize - 1, 0xFFFFFFFF);
                    g.fill(px, py, px + 1, py + cellSize - 1, 0xFFFFFFFF);
                    g.fill(px + cellSize - 2, py, px + cellSize - 1, py + cellSize - 1, 0xFFFFFFFF);
                }
            }
        }

        // --- numeric panel under map ---
        int panelTop = y0 + mapH + 4;
        int panelH = 78;
        g.fill(x0 - 2, panelTop, x0 + mapW + 2, panelTop + panelH, 0xC0101018);

        int tx = x0;
        int ty = panelTop + 2;
        int white = 0xFFE8E8E8;
        int dim = 0xFF9A9AAA;

        g.drawString(mc.font, here.toDebugString(), tx, ty, white, false);
        ty += 10;
        g.drawString(mc.font, "chunk " + (pos.getX() >> 4) + "," + (pos.getZ() >> 4), tx, ty, dim, false);
        ty += 11;

        if (snap == null) {
            g.drawString(mc.font, "no cache — /region sync", tx, ty, 0xFFFFAA66, false);
        } else {
            float infl = influenceAt(snap, pos.getX() >> 4, pos.getZ() >> 4);
            g.drawString(mc.font, String.format("infl  %.3f", infl), tx, ty, white, false); ty += 9;
            g.drawString(mc.font, String.format("dist  %.3f", snap.disturbance), tx, ty, white, false); ty += 9;
            g.drawString(mc.font, String.format("play  %.3f", snap.playerActivity), tx, ty, white, false); ty += 9;
            g.drawString(mc.font, String.format("anom  %.3f", snap.anomalyActivity), tx, ty, white, false); ty += 9;
            g.drawString(mc.font, String.format("noise %.3f", snap.noise), tx, ty, white, false); ty += 9;
            g.drawString(mc.font, "ctr " + snap.centers.size() + "  [" + param.name().toLowerCase() + "]", tx, ty, dim, false);
        }
    }

    private static float influenceAt(ClientRegionCache.Snapshot snap, int cx, int cz) {
        float sum = 0f;
        for (ActivityCenter c : snap.centers) {
            sum += c.influenceAtChunk(cx, cz, RegionalData.DEFAULT_INFLUENCE_RADIUS_CHUNKS);
        }
        return sum < 0f ? 0f : Math.min(1f, sum);
    }

    private static float sampleHeat(RegionId id, BlockPos playerPos, boolean isHere) {
        ClientRegionCache.Snapshot snap = ClientRegionCache.get(id);
        if (snap == null) return 0f;
        return switch (param) {
            case DISTURBANCE -> snap.disturbance;
            case PLAYER_ACTIVITY -> snap.playerActivity;
            case ANOMALY -> snap.anomalyActivity;
            case INFLUENCE -> {
                if (!isHere) {
                    float max = 0f;
                    for (ActivityCenter c : snap.centers) {
                        if (c.strength() > max) max = c.strength();
                    }
                    yield max;
                }
                yield influenceAt(snap, playerPos.getX() >> 4, playerPos.getZ() >> 4);
            }
        };
    }

    private static int heatToColor(float h) {
        h = Math.max(0f, Math.min(1f, h));
        int a = 0xC0;
        if (h < 0.02f) return (a << 24) | 0x1A1A22;
        float r, g, b;
        if (h < 0.5f) {
            float t = h * 2f;
            r = 0.15f + 0.75f * t;
            g = 0.45f + 0.45f * t;
            b = 0.85f - 0.55f * t;
        } else {
            float t = (h - 0.5f) * 2f;
            r = 0.9f;
            g = 0.9f - 0.75f * t;
            b = 0.3f - 0.25f * t;
        }
        int ri = (int) (r * 255) & 0xFF;
        int gi = (int) (g * 255) & 0xFF;
        int bi = (int) (b * 255) & 0xFF;
        return (a << 24) | (ri << 16) | (gi << 8) | bi;
    }
}
