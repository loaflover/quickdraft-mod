package io.github.loaflover.quickdraft;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

public final class Quickdraft {
    public static final Logger LOG = LoggerFactory.getLogger("Quickdraft");
    /** Name of the mixin that changes how maps are drawn, or an empty string. Null until first looked up. */
    private static String conflict;
    private static boolean bypass;

    private Quickdraft() {
    }

    /** Returns true when the map was drawn here, false to let the game draw it. */
    public static boolean draw(Level level, Entity entity, MapItemSavedData map) {
        if (bypass || !(level instanceof ServerLevel server) || !(entity instanceof Player player)) return false;
        // Maps of the Nether are only random noise, and the debug world has no stored blocks.
        if (server.dimensionType().hasCeiling() || server.isDebug() || !server.getServer().isSameThread()) return false;
        if (!conflict().isEmpty()) return false;
        MapDrawer.draw(server, player, map);
        return true;
    }

    private static String conflict() {
        if (conflict == null) {
            conflict = findConflict();
            if (!conflict.isEmpty()) LOG.info("{} changes how maps are drawn, so Quickdraft leaves drawing to the game.", conflict);
        }
        return conflict;
    }

    /** Looks for other mods' code inside the drawing method. Code that only runs before it is harmless. */
    private static String findConflict() {
        try {
            for (Method m : MapItem.class.getDeclaredMethods()) {
                MixinMerged merged = m.getAnnotation(MixinMerged.class);
                if (merged == null || merged.mixin().startsWith("io.github.loaflover.quickdraft.")) continue;
                String name = m.getName().toLowerCase(Locale.ROOT);
                Class<?>[] p = m.getParameterTypes();
                if (name.startsWith("handler$")) {
                    boolean drawing = p.length > 3 && p[0] == Level.class && p[1] == Entity.class && p[2] == MapItemSavedData.class;
                    if (drawing && !(p.length == 4 && p[3] == CallbackInfo.class)) return merged.mixin();
                } else if (name.startsWith("redirect$") || name.startsWith("modify") || name.startsWith("wrap")
                        || name.startsWith("constant$") || name.startsWith("args$") || name.startsWith("localvar$")) {
                    return merged.mixin();
                }
            }
            return "";
        } catch (Throwable t) {
            LOG.warn("Could not check for other map mods, leaving drawing to the game", t);
            return "An unknown mod";
        }
    }

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("quickdraft").requires(s -> s.hasPermission(2))
                .then(Commands.literal("test").executes(c -> test(c.getSource(), 0))
                        .then(Commands.argument("scale", IntegerArgumentType.integer(0, 4))
                                .executes(c -> test(c.getSource(), IntegerArgumentType.getInteger(c, "scale"))))));
    }

    /** Draws the same blank map both ways where the player stands, and compares the time, and the colours after every tick. */
    private static int test(CommandSourceStack source, int scale) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        if (!conflict().isEmpty()) {
            source.sendFailure(Component.literal("Quickdraft is standing aside: " + conflict + " changes how maps are drawn."));
            return 0;
        }
        if (level.dimensionType().hasCeiling() || level.isDebug()) {
            source.sendFailure(Component.literal("Quickdraft does nothing in this dimension."));
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        long[] time = new long[2];
        boolean same = true;
        int rounds = 12;
        int ticks = 32;
        int filled = 0;
        for (int round = -4; round < rounds; round++) {
            byte[][][] colors = new byte[2][ticks][];
            for (int way = 0; way < 2; way++) {
                MapItemSavedData map = MapItemSavedData.createFresh(player.getX(), player.getZ(), (byte) scale, true, false, level.dimension());
                bypass = way == 0;
                try {
                    for (int tick = 0; tick < ticks; tick++) {
                        long start = System.nanoTime();
                        ((MapItem) Items.FILLED_MAP).update(level, player, map);
                        // The first rounds load chunks and warm up, so they do not count.
                        if (round >= 0) time[way] += System.nanoTime() - start;
                        colors[way][tick] = map.colors.clone();
                    }
                } finally {
                    bypass = false;
                }
            }
            same &= Arrays.deepEquals(colors[0], colors[1]);
            filled = ticks;
            while (filled > 1 && Arrays.equals(colors[0][filled - 2], colors[0][ticks - 1])) filled--;
        }
        double game = time[0] / 1e6 / rounds / ticks;
        double ours = time[1] / 1e6 / rounds / ticks;
        String text = String.format(Locale.ROOT, "Map scale %d: game %.3f ms per tick, Quickdraft %.3f ms, %.1f times faster. Colours after every tick: %s. "
                        + "A blank map here is full after %d tick(s) in the normal game.",
                scale, game, ours, game / ours, same ? "identical" : "DIFFERENT", filled);
        source.sendSuccess(() -> Component.literal(text), false);
        LOG.info(text);
        return same ? 1 : 0;
    }
}
