package com.richardtwi.worldwake.debug;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.context.CommandContext;
import com.richardtwi.worldwake.memory.ActivityCenter;
import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import com.richardtwi.worldwake.memory.RegionPropagation;
import com.richardtwi.worldwake.network.ModNetworking;
import com.richardtwi.worldwake.trace.TraceManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class DebugCommands {

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_PARAMS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(new String[]{
                    "disturbance", "playerActivity", "vegetationPressure",
                    "wildlifeActivity", "noise", "familiarity", "anomalyActivity"
            }, builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_PRESETS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(new String[]{
                    "calm", "settled", "disturbed", "anomaly", "dead", "border"
            }, builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_DEBUG_MODES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(new String[]{
                    "off", "boundaries", "points", "map", "both", "cycle"
            }, builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_HUD_PARAMS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(new String[]{
                    "influence", "disturbance", "player", "anomaly", "cycle"
            }, builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_BOOL = (ctx, builder) ->
            SharedSuggestionProvider.suggest(new String[]{"on", "off", "true", "false"}, builder);


    private DebugCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("worldwake")
                .requires(src -> src.hasPermission(2));

        // region
        LiteralArgumentBuilder<CommandSourceStack> region = Commands.literal("region");
        region.then(Commands.literal("info").executes(DebugCommands::infoHere));
        region.then(Commands.literal("here").executes(DebugCommands::infoHere));
        region.then(Commands.literal("list").executes(DebugCommands::listRegions));
        region.then(Commands.literal("centers").executes(DebugCommands::listCenters));
        region.then(Commands.literal("sync").executes(DebugCommands::syncCache));
        region.then(Commands.literal("propagate").executes(ctx -> {
            ServerLevel level = ctx.getSource().getLevel();
            RegionPropagation.runPass(level);
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a[WORLDWAKE] §fPropagation pass done"), false);
            return 1;
        }));

        region.then(Commands.literal("set")
                .then(Commands.argument("param", StringArgumentType.word()).suggests(SUGGEST_PARAMS)
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0f, 1f))
                                .executes(DebugCommands::setParam))));

        region.then(Commands.literal("add")
                .then(Commands.argument("param", StringArgumentType.word()).suggests(SUGGEST_PARAMS)
                        .then(Commands.argument("delta", FloatArgumentType.floatArg(-1f, 1f))
                                .executes(DebugCommands::addParam))));

        // center strength at player chunk
        region.then(Commands.literal("center")
                .then(Commands.literal("set")
                        .then(Commands.argument("strength", FloatArgumentType.floatArg(0f, 1f))
                                .executes(DebugCommands::setCenterHere)))
                .then(Commands.literal("add")
                        .then(Commands.argument("delta", FloatArgumentType.floatArg(-1f, 1f))
                                .executes(DebugCommands::addCenterHere)))
                .then(Commands.literal("info")
                        .executes(DebugCommands::centerInfoHere)));

        
        region.then(Commands.literal("preset")
                .then(Commands.argument("name", StringArgumentType.word()).suggests(SUGGEST_PRESETS)
                        .executes(DebugCommands::applyPreset))
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[WORLDWAKE] §fpresets: " + RegionPresets.list()), false);
                    return 1;
                }));

        
        region.then(Commands.literal("protect")
                .executes(ctx -> setProtect(ctx, true))
                .then(Commands.literal("on").executes(ctx -> setProtect(ctx, true)))
                .then(Commands.literal("off").executes(ctx -> setProtect(ctx, false))));

        
        region.then(Commands.literal("trace")
                .then(Commands.literal("refresh").executes(DebugCommands::refreshTrace))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayer();
                    if (player == null) return 0;
                    RegionManager mgr = RegionManager.of(player.serverLevel());
                    var data = mgr.getOrCreate(mgr.regionAt(player.blockPosition()));
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[WORLDWAKE] §ftrace=" + data.getTraceKind() +
                            (data.hasTracePos() ? " at " + data.getTracePos().toShortString() : " (none)")
                    ), false);
                    return 1;
                }));

        root.then(region);

        // debug visual
        LiteralArgumentBuilder<CommandSourceStack> debug = Commands.literal("debug");

        debug.then(Commands.literal("mode")
                .then(Commands.argument("mode", StringArgumentType.word()).suggests(SUGGEST_DEBUG_MODES)
                        .executes(DebugCommands::setMode))
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[WORLDWAKE] §fdebug mode = " + DebugState.getMode()), false);
                    return 1;
                }));

        debug.then(Commands.literal("opacity")
                .then(Commands.argument("value", FloatArgumentType.floatArg(0.05f, 1f))
                        .executes(ctx -> {
                            float v = FloatArgumentType.getFloat(ctx, "value");
                            DebugState.setOpacity(v);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[WORLDWAKE] §fopacity = " + v), false);
                            return 1;
                        })));

        debug.then(Commands.literal("range")
                .then(Commands.argument("value", IntegerArgumentType.integer(1, 8))
                        .executes(ctx -> {
                            int v = IntegerArgumentType.getInteger(ctx, "value");
                            DebugState.setViewRangeRegions(v);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[WORLDWAKE] §fview range = " + v + " regions"), false);
                            return 1;
                        })));

        // Y plane lock
        debug.then(Commands.literal("y")
                .then(Commands.argument("value", FloatArgumentType.floatArg(-64f, 320f))
                        .executes(ctx -> {
                            float y = FloatArgumentType.getFloat(ctx, "value");
                            DebugState.setFixedY(y);
                            DebugState.setFollowPlayerY(false);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[WORLDWAKE] §ffixedY = " + y + " (follow=off)"), false);
                            return 1;
                        }))
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[WORLDWAKE] §ffixedY = " + DebugState.getFixedY() +
                            ", follow = " + DebugState.isFollowPlayerY()), false);
                    return 1;
                }));

        debug.then(Commands.literal("snap")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayer();
                    if (player == null) {
                        ctx.getSource().sendFailure(Component.literal("Only players"));
                        return 0;
                    }
                    DebugState.snapY(player.getY());
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[WORLDWAKE] §fsnapped fixedY = " + DebugState.getFixedY()), false);
                    return 1;
                }));

        debug.then(Commands.literal("follow")
                .then(Commands.argument("value", StringArgumentType.word())
                        .executes(ctx -> {
                            String v = StringArgumentType.getString(ctx, "value");
                            boolean on = v.equalsIgnoreCase("true") || v.equals("1") || v.equalsIgnoreCase("on");
                            DebugState.setFollowPlayerY(on);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[WORLDWAKE] §ffollowPlayerY = " + on), false);
                            return 1;
                        })));

        debug.then(Commands.literal("height")
                .then(Commands.argument("value", FloatArgumentType.floatArg(4f, 128f))
                        .executes(ctx -> {
                            float h = FloatArgumentType.getFloat(ctx, "value");
                            DebugState.setPillarHeight(h);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[WORLDWAKE] §fpillarHeight = " + h), false);
                            return 1;
                        })));

        debug.then(Commands.literal("hud")
                .then(Commands.literal("on").executes(ctx -> {
                    RegionMapOverlay.setVisible(true);
                    ctx.getSource().sendSuccess(() -> Component.literal("§a[WORLDWAKE] §fhud on"), false);
                    return 1;
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    RegionMapOverlay.setVisible(false);
                    ctx.getSource().sendSuccess(() -> Component.literal("§a[WORLDWAKE] §fhud off"), false);
                    return 1;
                }))
                .then(Commands.literal("param")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(SUGGEST_HUD_PARAMS)
                                .executes(ctx -> {
                                    String n = StringArgumentType.getString(ctx, "name").toLowerCase();
                                    RegionMapOverlay.HeatParam p = switch (n) {
                                        case "influence", "i" -> RegionMapOverlay.HeatParam.INFLUENCE;
                                        case "disturbance", "d" -> RegionMapOverlay.HeatParam.DISTURBANCE;
                                        case "player", "pa", "playeractivity" -> RegionMapOverlay.HeatParam.PLAYER_ACTIVITY;
                                        case "anomaly", "a" -> RegionMapOverlay.HeatParam.ANOMALY;
                                        case "cycle", "next" -> null;
                                        default -> null;
                                    };
                                    if (n.equals("cycle") || n.equals("next")) {
                                        RegionMapOverlay.cycleParam();
                                    } else if (p == null) {
                                        ctx.getSource().sendFailure(Component.literal(
                                                "param: influence|disturbance|player|anomaly|cycle"));
                                        return 0;
                                    } else {
                                        RegionMapOverlay.setParam(p);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§a[WORLDWAKE] §fhud param = " + RegionMapOverlay.getParam()), false);
                                    return 1;
                                }))
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[WORLDWAKE] §fhud param = " + RegionMapOverlay.getParam()), false);
                            return 1;
                        })));

        root.then(debug);
        dispatcher.register(root);
    }

    private static void pushCache(RegionManager mgr, RegionId id) {
        RegionalData data = mgr.getOrCreate(id);
        ClientRegionCache.put(id, data);
    }

    private static int syncCache(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        ModNetworking.syncAround(player, 2);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §fSynced regions via network (r=2)"
        ), false);
        return 1;
    }

    private static int listCenters(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        RegionManager mgr = RegionManager.of(player.serverLevel());
        RegionId id = mgr.regionAt(player.blockPosition());
        RegionalData data = mgr.getOrCreate(id);
        pushCache(mgr, id);

        if (data.centerCount() == 0) {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a[WORLDWAKE] §7No activity centers in " + id.toDebugString()), false);
            return 1;
        }

        StringBuilder sb = new StringBuilder("§a[WORLDWAKE] §fCenters in " + id.toDebugString() + ":\n");
        for (ActivityCenter c : data.getCenters()) {
            sb.append("  ").append(c).append("\n");
        }
        BlockPos pos = player.blockPosition();
        float infl = data.stackedInfluenceAtChunk(pos.getX() >> 4, pos.getZ() >> 4);
        sb.append("  influence here = ").append(String.format("%.3f", infl));
        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    private static int setCenterHere(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        float strength = FloatArgumentType.getFloat(ctx, "strength");
        RegionManager mgr = RegionManager.of(player.serverLevel());
        BlockPos pos = player.blockPosition();
        mgr.setCenterStrengthAt(pos, strength);
        RegionId id = mgr.regionAt(pos);
        pushCache(mgr, id);

        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §fCenter at chunk " + (pos.getX() >> 4) + "," + (pos.getZ() >> 4) +
                " strength = " + String.format("%.3f", strength)
        ), true);
        return 1;
    }

    private static int addCenterHere(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        float delta = FloatArgumentType.getFloat(ctx, "delta");
        RegionManager mgr = RegionManager.of(player.serverLevel());
        BlockPos pos = player.blockPosition();
        mgr.addCenterStrengthAt(pos, delta);
        RegionId id = mgr.regionAt(pos);
        pushCache(mgr, id);

        ActivityCenter c = mgr.getOrCreate(id).findCenter(pos.getX() >> 4, pos.getZ() >> 4).orElse(null);
        float str = c != null ? c.strength() : 0f;
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §fCenter strength now " + String.format("%.3f", str) +
                " at chunk " + (pos.getX() >> 4) + "," + (pos.getZ() >> 4)
        ), true);
        return 1;
    }

    private static int centerInfoHere(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        RegionManager mgr = RegionManager.of(player.serverLevel());
        BlockPos pos = player.blockPosition();
        RegionId id = mgr.regionAt(pos);
        RegionalData data = mgr.getOrCreate(id);
        pushCache(mgr, id);

        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        var opt = data.findCenter(cx, cz);
        float infl = data.stackedInfluenceAtChunk(cx, cz);

        if (opt.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a[WORLDWAKE] §7No center in this chunk (" + cx + "," + cz + "), influence=" +
                    String.format("%.3f", infl)), false);
        } else {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a[WORLDWAKE] §f" + opt.get() + ", stackedInfluence=" + String.format("%.3f", infl)), false);
        }
        return 1;
    }

    
    
    private static int setProtect(CommandContext<CommandSourceStack> ctx, boolean value) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        RegionManager mgr = RegionManager.of(player.serverLevel());
        RegionId id = mgr.regionAt(player.blockPosition());
        RegionalData data = mgr.getOrCreate(id);
        data.setProtected(value, player.serverLevel().getGameTime());
        mgr.markDirty();
        ModNetworking.syncAround(player, 1);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §f" + id.toDebugString() + " protected=" + value), true);
        return 1;
    }

    
    private static int refreshTrace(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        TraceManager.forceHere(player.serverLevel(), player.blockPosition());
        RegionManager mgr = RegionManager.of(player.serverLevel());
        var data = mgr.getOrCreate(mgr.regionAt(player.blockPosition()));
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §ftrace refreshed → " + data.getTraceKind()
        ), true);
        return 1;
    }

    private static int applyPreset(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "name");
        String result = RegionPresets.apply(player.serverLevel(), player.blockPosition(), name);
        if (result == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown preset. " + RegionPresets.list()));
            return 0;
        }
        ModNetworking.syncAround(player, 1);
        ctx.getSource().sendSuccess(() -> Component.literal("§a[WORLDWAKE] §f" + result), true);
        return 1;
    }

    private static int setMode(CommandContext<CommandSourceStack> ctx) {
        String raw = StringArgumentType.getString(ctx, "mode").toLowerCase();
        DebugState.Mode mode = switch (raw) {
            case "off", "0", "none" -> DebugState.Mode.OFF;
            case "boundaries", "bounds", "border", "b" -> DebugState.Mode.BOUNDARIES;
            case "points", "point", "p" -> DebugState.Mode.POINTS;
            case "map", "heat", "m" -> DebugState.Mode.MAP;
            case "both", "all" -> DebugState.Mode.BOTH;
            case "cycle", "next" -> {
                DebugState.cycleMode();
                yield DebugState.getMode();
            }
            default -> null;
        };
        if (mode == null) {
            ctx.getSource().sendFailure(Component.literal(
                    "Unknown mode. Use: off, boundaries, points, map, both, cycle"));
            return 0;
        }
        if (!raw.equals("cycle") && !raw.equals("next")) {
            DebugState.setMode(mode);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §fdebug mode = " + DebugState.getMode()), false);
        return 1;
    }

    private static int infoHere(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        RegionManager mgr = RegionManager.of(player.serverLevel());
        BlockPos pos = player.blockPosition();
        RegionId id = mgr.regionAt(pos);
        RegionalData data = mgr.getOrCreate(id);
        pushCache(mgr, id);

        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §fRegion " + id.toDebugString() + "\n" +
                "  disturbance        = " + fmt(data.getDisturbance()) + "\n" +
                "  playerActivity     = " + fmt(data.getPlayerActivity()) + "\n" +
                "  vegetationPressure = " + fmt(data.getVegetationPressure()) + "\n" +
                "  wildlifeActivity   = " + fmt(data.getWildlifeActivity()) + "\n" +
                "  noise              = " + fmt(data.getNoise()) + "\n" +
                "  familiarity        = " + fmt(data.getFamiliarity()) + "\n" +
                "  anomalyActivity    = " + fmt(data.getAnomalyActivity()) + "\n" +
                "  centers            = " + data.centerCount() + "\n" +
                "  protected          = " + data.isProtected() + "\n" +
                "  eco                = " + data.getEcosystem() + "\n" +
                "  trace              = " + data.getTraceKind() + "\n" +
                "  influence here     = " + fmt(data.stackedInfluenceAtChunk(pos.getX() >> 4, pos.getZ() >> 4)) + "\n" +
                "  lastModified       = " + data.getLastModifiedGameTime() + "\n" +
                "  loaded regions     = " + mgr.loadedCount()
        ), false);
        return 1;
    }

    private static int listRegions(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        RegionManager mgr = RegionManager.of(level);
        if (mgr.loadedCount() == 0) {
            ctx.getSource().sendSuccess(() -> Component.literal("§a[WORLDWAKE] §7No regions loaded yet"), false);
            return 1;
        }
        StringBuilder sb = new StringBuilder("§a[WORLDWAKE] §fLoaded regions (" + mgr.loadedCount() + "):\n");
        for (RegionId id : mgr.loadedRegions()) {
            sb.append("  ").append(mgr.describe(id)).append("\n");
            pushCache(mgr, id);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    private static int setParam(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        String param = StringArgumentType.getString(ctx, "param").toLowerCase();
        float value = FloatArgumentType.getFloat(ctx, "value");
        RegionManager mgr = RegionManager.of(player.serverLevel());
        RegionId id = mgr.regionAt(player.blockPosition());
        if (!applySet(mgr, id, param, value)) {
            ctx.getSource().sendFailure(Component.literal("Unknown param"));
            return 0;
        }
        pushCache(mgr, id);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §fSet " + param + " = " + fmt(value) + " on " + id.toDebugString()), true);
        return 1;
    }

    private static int addParam(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("Only players"));
            return 0;
        }
        String param = StringArgumentType.getString(ctx, "param").toLowerCase();
        float delta = FloatArgumentType.getFloat(ctx, "delta");
        RegionManager mgr = RegionManager.of(player.serverLevel());
        RegionId id = mgr.regionAt(player.blockPosition());
        RegionalData data = mgr.getOrCreate(id);
        float before = readParam(data, param);
        if (Float.isNaN(before)) {
            ctx.getSource().sendFailure(Component.literal("Unknown param: " + param));
            return 0;
        }
        if (!applyAdd(mgr, id, param, delta)) {
            ctx.getSource().sendFailure(Component.literal("Cannot add to param: " + param));
            return 0;
        }
        pushCache(mgr, id);
        float after = readParam(mgr.getOrCreate(id), param);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[WORLDWAKE] §f" + param + ": " + fmt(before) + " → " + fmt(after)), true);
        return 1;
    }

    private static boolean applySet(RegionManager mgr, RegionId id, String param, float value) {
        return switch (param) {
            case "disturbance", "d" -> { mgr.setDisturbance(id, value); yield true; }
            case "playeractivity", "pa", "player" -> { mgr.setPlayerActivity(id, value); yield true; }
            case "vegetationpressure", "vp", "vegetation" -> { mgr.setVegetationPressure(id, value); yield true; }
            case "wildlifeactivity", "wa", "wildlife" -> { mgr.setWildlifeActivity(id, value); yield true; }
            case "noise", "n" -> { mgr.setNoise(id, value); yield true; }
            case "familiarity", "f" -> { mgr.setFamiliarity(id, value); yield true; }
            case "anomalyactivity", "a", "anomaly" -> { mgr.setAnomalyActivity(id, value); yield true; }
            default -> false;
        };
    }

    private static boolean applyAdd(RegionManager mgr, RegionId id, String param, float delta) {
        return switch (param) {
            case "disturbance", "d" -> { mgr.addDisturbance(id, delta); yield true; }
            case "playeractivity", "pa", "player" -> { mgr.addPlayerActivity(id, delta); yield true; }
            case "vegetationpressure", "vp", "vegetation" -> {
                mgr.setVegetationPressure(id, mgr.getOrCreate(id).getVegetationPressure() + delta); yield true;
            }
            case "wildlifeactivity", "wa", "wildlife" -> {
                mgr.setWildlifeActivity(id, mgr.getOrCreate(id).getWildlifeActivity() + delta); yield true;
            }
            case "noise", "n" -> {
                mgr.setNoise(id, mgr.getOrCreate(id).getNoise() + delta); yield true;
            }
            case "familiarity", "f" -> {
                mgr.setFamiliarity(id, mgr.getOrCreate(id).getFamiliarity() + delta); yield true;
            }
            case "anomalyactivity", "a", "anomaly" -> {
                mgr.setAnomalyActivity(id, mgr.getOrCreate(id).getAnomalyActivity() + delta); yield true;
            }
            default -> false;
        };
    }

    private static float readParam(RegionalData data, String param) {
        return switch (param) {
            case "disturbance", "d" -> data.getDisturbance();
            case "playeractivity", "pa", "player" -> data.getPlayerActivity();
            case "vegetationpressure", "vp", "vegetation" -> data.getVegetationPressure();
            case "wildlifeactivity", "wa", "wildlife" -> data.getWildlifeActivity();
            case "noise", "n" -> data.getNoise();
            case "familiarity", "f" -> data.getFamiliarity();
            case "anomalyactivity", "a", "anomaly" -> data.getAnomalyActivity();
            default -> Float.NaN;
        };
    }

    private static String fmt(float v) {
        return String.format("%.3f", v);
    }
}
