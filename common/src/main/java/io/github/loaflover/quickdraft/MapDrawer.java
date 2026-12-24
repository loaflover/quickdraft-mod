package io.github.loaflover.quickdraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * Does what the game's MapItem.update does, with the same result for every pixel. It counts colours in arrays instead
 * of building a sorted collection per pixel, reads blocks straight from their section, and skips pixels outside the
 * drawn circle that nothing depends on.
 */
final class MapDrawer {
    private MapDrawer() {
    }

    static void draw(ServerLevel level, Player player, MapItemSavedData map) {
        int size = 1 << map.scale;
        int area = size * size;
        int playerX = Mth.floor(player.getX() - map.centerX) / size + 64;
        int playerZ = Mth.floor(player.getZ() - map.centerZ) / size + 64;
        int radius = 128 / size;
        int radiusSq = radius * radius;
        int solidSq = (radius - 2) * (radius - 2);
        int minY = level.getMinBuildHeight();
        // Banner markers are checked per block, so nothing may be skipped while there are any.
        boolean banners = !map.getBanners().isEmpty();

        MapItemSavedData.HoldingPlayer holder = map.getHoldingPlayer(player);
        ++holder.step;

        int[] counts = new int[64];
        MapColor[] seen = new MapColor[64];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        LevelChunk chunk = null;
        Heightmap heights = null;
        LevelChunkSection[] sections = null;
        int chunkX = 0;
        int chunkZ = 0;
        boolean changed = false;

        for (int px = playerX - radius + 1; px < playerX + radius; px++) {
            if ((px & 15) != (holder.step & 15) && !changed) continue;
            changed = false;
            if (px < 0 || px >= 128) continue;
            double previous = 0;
            int dx = Mth.square(px - playerX);
            int end = Math.min(128, playerZ + radius);
            for (int pz = Math.max(-1, playerZ - radius - 1); pz < end; pz++) {
                int distance = dx + Mth.square(pz - playerZ);
                boolean drawn = pz >= 0 && distance < radiusSq && (distance <= solidSq || (px + pz & 1) != 0);
                // Shading compares each pixel with the one before it, so that one is needed too.
                boolean needed = drawn || pz + 1 < end && dx + Mth.square(pz + 1 - playerZ) < radiusSq;
                if (!needed && !banners) continue;

                int blockX = (map.centerX / size + px - 64) * size;
                int blockZ = (map.centerZ / size + pz - 64) * size;
                int cx = SectionPos.blockToSectionCoord(blockX);
                int cz = SectionPos.blockToSectionCoord(blockZ);
                if (chunk == null || cx != chunkX || cz != chunkZ) {
                    chunk = level.getChunk(cx, cz);
                    chunkX = cx;
                    chunkZ = cz;
                    chunk.getHeight(Heightmap.Types.WORLD_SURFACE, blockX, blockZ);
                    heights = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE);
                    sections = chunk.getSections();
                }
                if (chunk.isEmpty()) continue;

                int kinds = 0;
                int depth = 0;
                double height = 0;
                for (int ox = 0; ox < size; ox++) {
                    for (int oz = 0; oz < size; oz++) {
                        int x = blockX + ox;
                        int z = blockZ + oz;
                        int y = heights.getFirstAvailable(x & 15, z & 15);
                        MapColor color;
                        pos.set(x, 0, z);
                        if (y <= minY + 1) {
                            color = Blocks.BEDROCK.defaultBlockState().getMapColor(level, pos);
                        } else {
                            BlockState state;
                            do {
                                pos.setY(--y);
                                state = block(sections, minY, x, y, z);
                                color = state.getMapColor(level, pos);
                            } while (color == MapColor.NONE && y > minY);
                            if (y > minY) {
                                FluidState fluid = state.getFluidState();
                                if (!fluid.isEmpty()) {
                                    int below = y - 1;
                                    BlockState under;
                                    do {
                                        under = block(sections, minY, x, below--, z);
                                        depth++;
                                    } while (below > minY && !under.getFluidState().isEmpty());
                                    if (!state.is(Blocks.WATER) && !state.isFaceSturdy(level, pos, Direction.UP)) {
                                        color = fluid.createLegacyBlock().getMapColor(level, pos);
                                    }
                                }
                            }
                        }
                        if (banners) map.checkBanners(level, x, z);
                        height += (double) y / area;
                        // Kept in order of first appearance, which decides ties.
                        int kind = 0;
                        while (kind < kinds && seen[kind] != color) kind++;
                        if (kind == kinds) {
                            seen[kinds] = color;
                            counts[kinds++] = 0;
                        }
                        counts[kind]++;
                    }
                }

                if (drawn) {
                    int best = 0;
                    for (int kind = 1; kind < kinds; kind++) if (counts[kind] > counts[best]) best = kind;
                    MapColor color = seen[best];
                    double shade;
                    MapColor.Brightness brightness;
                    if (color == MapColor.WATER) {
                        shade = (depth / area) * 0.1 + (px + pz & 1) * 0.2;
                        brightness = shade < 0.5 ? MapColor.Brightness.HIGH : shade > 0.9 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                    } else {
                        shade = (height - previous) * 4.0 / (size + 4) + ((px + pz & 1) - 0.5) * 0.4;
                        brightness = shade > 0.6 ? MapColor.Brightness.HIGH : shade < -0.6 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                    }
                    changed |= map.updateColor(px, pz, color.getPackedId(brightness));
                }
                previous = height;
            }
        }
    }

    private static BlockState block(LevelChunkSection[] sections, int minY, int x, int y, int z) {
        int index = (y >> 4) - (minY >> 4);
        if (index < 0 || index >= sections.length) return Blocks.AIR.defaultBlockState();
        LevelChunkSection section = sections[index];
        return section.hasOnlyAir() ? Blocks.AIR.defaultBlockState() : section.getBlockState(x & 15, y & 15, z & 15);
    }
}
