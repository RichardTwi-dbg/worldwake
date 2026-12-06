package com.richardtwi.worldwake.trace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Крупные «следы края» — композиции 7×7, несколько вариантов на kind.
 */
public final class TracePlacement {

    private static final int CLEAR_R = 3;
    private static final int CLEAR_H = 5;

    private TracePlacement() {}

    public static BlockPos findSolidSurface(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos top = new BlockPos(x, y, z);

        for (int i = 0; i < 10; i++) {
            BlockPos ground = top.below(i);
            BlockState state = level.getBlockState(ground);
            BlockState above = level.getBlockState(ground.above());

            if (isInvalidGround(state)) continue;
            if (!isSolidGround(state)) continue;
            if (above.isAir() || isReplaceablePlant(above)) {
                return ground;
            }
        }
        return null;
    }

    private static boolean isSolidGround(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM) || state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE) || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.SNOW_BLOCK) || state.is(BlockTags.LOGS)
                || state.is(Blocks.ANDESITE) || state.is(Blocks.DIORITE)
                || state.is(Blocks.GRANITE) || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE) || state.is(Blocks.CLAY);
    }

    private static boolean isInvalidGround(BlockState state) {
        if (state.isAir()) return true;
        if (!state.getFluidState().isEmpty()) return true;
        if (state.is(Blocks.WATER) || state.is(Blocks.LAVA) || state.is(Blocks.ICE)
                || state.is(Blocks.BLUE_ICE) || state.is(Blocks.PACKED_ICE)) return true;
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.SAPLINGS) || state.is(Blocks.MOSS_CARPET)
                || state.is(Blocks.SNOW) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.SEAGRASS)
                || state.is(Blocks.KELP) || state.is(Blocks.VINE)
                || state.is(Blocks.LILY_PAD)) return true;
        return false;
    }

    private static boolean isReplaceablePlant(BlockState state) {
        return state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.SNOW) || state.is(BlockTags.FLOWERS)
                || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.BROWN_MUSHROOM)
                || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.MOSS_CARPET)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN);
    }

    public static void clearFootprint(ServerLevel level, BlockPos center) {
        for (int dy = 0; dy <= CLEAR_H; dy++) {
            for (int dx = -CLEAR_R; dx <= CLEAR_R; dx++) {
                for (int dz = -CLEAR_R; dz <= CLEAR_R; dz++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(p);
                    if (isOurTraceBlock(s) || isReplaceablePlant(s)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    private static boolean isOurTraceBlock(BlockState s) {
        return s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE)
                || s.is(Blocks.STONE) || s.is(Blocks.ANDESITE)
                || s.is(Blocks.COBBLESTONE_WALL) || s.is(Blocks.MOSSY_COBBLESTONE_WALL)
                || s.is(Blocks.STONE_BRICK_WALL) || s.is(Blocks.ANDESITE_WALL)
                || s.is(Blocks.OAK_FENCE) || s.is(Blocks.SPRUCE_FENCE)
                || s.is(Blocks.OAK_LOG) || s.is(Blocks.STRIPPED_OAK_LOG)
                || s.is(Blocks.STRIPPED_SPRUCE_LOG) || s.is(Blocks.SPRUCE_LOG)
                || s.is(Blocks.BONE_BLOCK) || s.is(Blocks.CRYING_OBSIDIAN)
                || s.is(Blocks.CRACKED_STONE_BRICKS) || s.is(Blocks.STONE_BRICKS)
                || s.is(Blocks.MOSSY_STONE_BRICKS) || s.is(Blocks.CHISELED_STONE_BRICKS)
                || s.is(Blocks.DEAD_BUSH) || s.is(Blocks.BROWN_MUSHROOM)
                || s.is(Blocks.RED_MUSHROOM) || s.is(Blocks.MOSS_CARPET)
                || s.is(Blocks.AZALEA) || s.is(Blocks.FLOWERING_AZALEA)
                || s.is(Blocks.CAMPFIRE) || s.is(Blocks.SOUL_CAMPFIRE)
                || s.is(Blocks.LANTERN) || s.is(Blocks.SOUL_LANTERN)
                || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.PODZOL)
                || s.is(Blocks.HANGING_ROOTS) || s.is(Blocks.ROOTED_DIRT)
                || s.is(Blocks.SCULK) || s.is(Blocks.SCULK_VEIN)
                || s.is(Blocks.POLISHED_BLACKSTONE) || s.is(Blocks.POLISHED_BLACKSTONE_BRICKS)
                || s.is(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)
                || s.is(Blocks.GILDED_BLACKSTONE) || s.is(Blocks.BLACKSTONE)
                || s.is(Blocks.TORCHFLOWER) || s.is(Blocks.SPORE_BLOSSOM)
                || s.is(BlockTags.FLOWERS) || s.is(Blocks.OXEYE_DAISY)
                || s.is(Blocks.CORNFLOWER) || s.is(Blocks.LILY_OF_THE_VALLEY)
                || s.is(Blocks.BARREL) || s.is(Blocks.HAY_BLOCK)
                || s.is(Blocks.SKELETON_SKULL) || s.is(Blocks.ZOMBIE_HEAD);
    }

    public static boolean place(ServerLevel level, BlockPos ground, TraceKind kind) {
        if (kind == TraceKind.NONE || ground == null) return false;
        RandomSource random = level.getRandom();
        BlockPos origin = ground.above();

        // убрать растения в зоне
        for (int dx = -CLEAR_R; dx <= CLEAR_R; dx++) {
            for (int dz = -CLEAR_R; dz <= CLEAR_R; dz++) {
                BlockPos p = origin.offset(dx, 0, dz);
                if (isReplaceablePlant(level.getBlockState(p))) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        clearFootprint(level, origin);

        return switch (kind) {
            case LIVING -> placeLiving(level, ground, random);
            case SCAR -> placeScar(level, ground, random);
            case WRONG -> placeWrong(level, ground, random);
            case HUSH -> placeHush(level, ground, random);
            default -> false;
        };
    }

    // ------------------------------------------------------------------
    // LIVING — живой край: круг мха, тотем, цветы, фонари
    // ------------------------------------------------------------------
    private static boolean placeLiving(ServerLevel level, BlockPos ground, RandomSource random) {
        int variant = random.nextInt(2);
        BlockPos c = ground.above();

        // кольцо пола
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 3) continue;
                BlockPos g = ground.offset(dx, 0, dz);
                if (isSolidGround(level.getBlockState(g)) || level.getBlockState(g).isAir()) {
                    if (random.nextFloat() < 0.7f) {
                        set(level, g, random.nextBoolean() ? Blocks.MOSS_BLOCK.defaultBlockState()
                                : Blocks.GRASS_BLOCK.defaultBlockState());
                    }
                }
                BlockPos top = g.above();
                if (level.getBlockState(top).isAir() && random.nextFloat() < 0.35f) {
                    set(level, top, Blocks.MOSS_CARPET.defaultBlockState());
                }
            }
        }

        // центральный тотем
        set(level, c, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        set(level, c.above(), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        set(level, c.above(2), Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
        set(level, c.above(3), Blocks.LANTERN.defaultBlockState());

        // боковые столбики
        Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction d : dirs) {
            BlockPos p = c.relative(d, 2);
            set(level, p, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            if (random.nextBoolean()) {
                set(level, p.above(), Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
            }
            if (random.nextFloat() < 0.5f) {
                set(level, p.above(random.nextBoolean() ? 1 : 2), Blocks.LANTERN.defaultBlockState());
            }
        }

        // зелень
        trySetAir(level, c.north().east(), Blocks.AZALEA.defaultBlockState());
        trySetAir(level, c.south().west(), Blocks.FLOWERING_AZALEA.defaultBlockState());
        trySetAir(level, c.north(2).west(), flower(random));
        trySetAir(level, c.south(2).east(), flower(random));
        if (variant == 1) {
            trySetAir(level, c.east(2).north(), Blocks.OXEYE_DAISY.defaultBlockState());
            trySetAir(level, c.west(2).south(), Blocks.CORNFLOWER.defaultBlockState());
        }
        return true;
    }

    // ------------------------------------------------------------------
    // SCAR — вырубка / лагерь: пни, костёр, ящики, тропа
    // ------------------------------------------------------------------
    private static boolean placeScar(ServerLevel level, BlockPos ground, RandomSource random) {
        BlockPos c = ground.above();

        // вытоптанная земля
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 10) continue;
                BlockPos g = ground.offset(dx, 0, dz);
                if (isSolidGround(level.getBlockState(g))) {
                    set(level, g, random.nextFloat() < 0.6f
                            ? Blocks.COARSE_DIRT.defaultBlockState()
                            : Blocks.PODZOL.defaultBlockState());
                }
            }
        }

        // пни
        placeStump(level, c.north(2).west(2), random);
        placeStump(level, c.south(2).east(2), random);
        if (random.nextBoolean()) placeStump(level, c.north(2).east(1), random);

        // костёр в центре
        set(level, c, Blocks.CAMPFIRE.defaultBlockState());
        set(level, c.north(), Blocks.COBBLESTONE.defaultBlockState());
        set(level, c.south(), Blocks.COBBLESTONE.defaultBlockState());
        set(level, c.east(), Blocks.COBBLESTONE.defaultBlockState());
        set(level, c.west(), Blocks.COBBLESTONE.defaultBlockState());

        // лежащие брёвна
        set(level, c.east(2), log(Direction.Axis.Z));
        set(level, c.east(2).south(), log(Direction.Axis.Z));
        set(level, c.west(2).north(), log(Direction.Axis.X));

        // бочка / сено
        trySetAir(level, c.south(2).west(), Blocks.BARREL.defaultBlockState());
        trySetAir(level, c.north(2).east(), Blocks.HAY_BLOCK.defaultBlockState());
        trySetAir(level, c.west(3), Blocks.DEAD_BUSH.defaultBlockState());
        trySetAir(level, c.east(3).north(), Blocks.DEAD_BUSH.defaultBlockState());

        // сломанная стенка
        set(level, c.north(3), Blocks.COBBLESTONE.defaultBlockState());
        set(level, c.north(3).above(), Blocks.COBBLESTONE_WALL.defaultBlockState());
        set(level, c.north(3).east(), Blocks.COBBLESTONE.defaultBlockState());
        return true;
    }

    // ------------------------------------------------------------------
    // WRONG — аномалия: чёрный камень, sculk, crying, сломанная геометрия
    // ------------------------------------------------------------------
    private static boolean placeWrong(ServerLevel level, BlockPos ground, RandomSource random) {
        BlockPos c = ground.above();

        // «больной» пол
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                BlockPos g = ground.offset(dx, 0, dz);
                BlockState floor = switch (random.nextInt(4)) {
                    case 0 -> Blocks.SCULK.defaultBlockState();
                    case 1 -> Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                    case 2 -> Blocks.POLISHED_BLACKSTONE.defaultBlockState();
                    default -> Blocks.BLACKSTONE.defaultBlockState();
                };
                set(level, g, floor);
            }
        }

        // главный обелиск — асимметрия
        set(level, c, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        set(level, c.above(), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        set(level, c.above(2), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        set(level, c.above(3), Blocks.SOUL_LANTERN.defaultBlockState());

        // кривой боковой столб
        BlockPos side = c.north().east();
        set(level, side, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
        set(level, side.above(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
        set(level, side.above(2), Blocks.SOUL_CAMPFIRE.defaultBlockState());

        // обломки
        set(level, c.south(2), Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
        set(level, c.south(2).west(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, c.west(2).north(), Blocks.GILDED_BLACKSTONE.defaultBlockState());
        trySetAir(level, c.east(2), Blocks.SCULK_VEIN.defaultBlockState());
        trySetAir(level, c.north(2).west(), Blocks.SCULK_VEIN.defaultBlockState());

        if (random.nextFloat() < 0.4f) {
            trySetAir(level, c.south().west(2).above(), Blocks.SKELETON_SKULL.defaultBlockState());
        }
        return true;
    }

    // ------------------------------------------------------------------
    // HUSH — выжженный / мёртвый край: кости, пепел, тишина
    // ------------------------------------------------------------------
    private static boolean placeHush(ServerLevel level, BlockPos ground, RandomSource random) {
        BlockPos c = ground.above();

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 12) continue;
                BlockPos g = ground.offset(dx, 0, dz);
                if (isSolidGround(level.getBlockState(g)) || level.getBlockState(g).isAir()) {
                    set(level, g, random.nextFloat() < 0.5f
                            ? Blocks.COARSE_DIRT.defaultBlockState()
                            : Blocks.ROOTED_DIRT.defaultBlockState());
                }
            }
        }

        // костяной круг
        set(level, c, Blocks.BONE_BLOCK.defaultBlockState());
        set(level, c.above(), Blocks.BONE_BLOCK.defaultBlockState());
        set(level, c.north(2), Blocks.BONE_BLOCK.defaultBlockState());
        set(level, c.south(2), Blocks.BONE_BLOCK.defaultBlockState());
        set(level, c.east(2), Blocks.BONE_BLOCK.defaultBlockState());
        set(level, c.west(2), Blocks.BONE_BLOCK.defaultBlockState());

        trySetAir(level, c.above(2), Blocks.DEAD_BUSH.defaultBlockState());
        trySetAir(level, c.north(2).above(), Blocks.DEAD_BUSH.defaultBlockState());
        trySetAir(level, c.east(2).above(), Blocks.DEAD_BUSH.defaultBlockState());
        trySetAir(level, c.north().east(), Blocks.BROWN_MUSHROOM.defaultBlockState());
        trySetAir(level, c.south().west(), Blocks.RED_MUSHROOM.defaultBlockState());
        trySetAir(level, c.south(2).east(), Blocks.DEAD_BUSH.defaultBlockState());

        if (random.nextBoolean()) {
            trySetAir(level, c.west(2).above(), Blocks.SKELETON_SKULL.defaultBlockState());
        }
        // потухший костёр
        set(level, c.south().east(2), Blocks.SOUL_CAMPFIRE.defaultBlockState());
        return true;
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------
    private static void placeStump(ServerLevel level, BlockPos pos, RandomSource random) {
        set(level, pos, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        if (random.nextBoolean()) {
            set(level, pos.above(), Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        }
    }

    private static BlockState log(Direction.Axis axis) {
        return Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState flower(RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> Blocks.OXEYE_DAISY.defaultBlockState();
            case 1 -> Blocks.CORNFLOWER.defaultBlockState();
            case 2 -> Blocks.LILY_OF_THE_VALLEY.defaultBlockState();
            default -> Blocks.AZURE_BLUET.defaultBlockState();
        };
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 3);
    }

    private static void trySetAir(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState cur = level.getBlockState(pos);
        if (cur.isAir() || isReplaceablePlant(cur)) {
            level.setBlock(pos, state, 3);
        }
    }
}
