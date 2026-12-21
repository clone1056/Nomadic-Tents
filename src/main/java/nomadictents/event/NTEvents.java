package nomadictents.event;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.clock.WorldClock;
import net.neoforged.bus.api.EventPriority;
import nomadictents.dimension.DimensionFactory;

import java.lang.ref.WeakReference;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import nomadictents.NTConfig;
import nomadictents.dimension.DynamicDimensionHelper;

/**
 * Note: as of 26.1 the tent dimension type uses the overworld's world clock (see the dimension type JSON),
 * so tent time is always in sync with the overworld and the old manual time-sync handlers were removed.
 */
public final class NTEvents {

    public static final class ForgeHandler {

        /**
         * Tents share the overworld clock, so vanilla lets players sleeping in a tent skip the night on their own.
         * When {@link NTConfig#SLEEPING_STRICT} is enabled, only allow it if every player in the respawn dimension
         * and in every other tent is sleeping too (the 1.21.1 behavior).
         */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onSleepFinished(final SleepFinishedTimeEvent event) {
            if (!(event.getLevel() instanceof ServerLevel level)) {
                return;
            }
            MinecraftServer server = level.getServer();
            // only levels that share the tents' clock (tents, and the overworld by default) are affected
            Optional<Holder<WorldClock>> tentClock = DimensionFactory.getDimensionTypeHolder(server).value().defaultClock();
            if (tentClock.isEmpty() || !tentClock.equals(level.dimensionType().defaultClock())) {
                return;
            }
            if (DynamicDimensionHelper.isInsideTent(level) && NTConfig.CONFIG.SLEEPING_STRICT.get() && !othersSleeping(server, level)) {
                event.setCanceled(true);
                return;
            }
            // Each level that finishes sleeping moves the shared clock to the next wake-up time. If another level
            // already did so moments ago, doing it again would skip a whole extra day.
            int now = server.getTickCount();
            if (lastSleepSkipServer.get() == server && now >= lastSleepSkipTick && now - lastSleepSkipTick < SLEEP_SKIP_WINDOW) {
                event.setCanceled(true);
                return;
            }
            lastSleepSkipServer = new WeakReference<>(server);
            lastSleepSkipTick = now;
        }

        /** Ticks after a night skip during which further skips of the shared clock are ignored (5 seconds) */
        private static final int SLEEP_SKIP_WINDOW = 100;
        // weak so a stopped single-player server is not kept in memory
        private static WeakReference<MinecraftServer> lastSleepSkipServer = new WeakReference<>(null);
        private static int lastSleepSkipTick;

        /**
         * @param server the server
         * @param level  the tent level whose players finished sleeping
         * @return true if every player in the respawn dimension and in every other tent is sleeping
         */
        private static boolean othersSleeping(MinecraftServer server, ServerLevel level) {
            ServerLevel respawn = server.getLevel(NTConfig.CONFIG.getRespawnDimension());
            if (respawn != null && !arePlayersSleeping(respawn)) {
                return false;
            }
            for (ResourceKey<Level> tentKey : DynamicDimensionHelper.getTents(server)) {
                ServerLevel tent = server.getLevel(tentKey);
                if (tent != null && tent != level && !arePlayersSleeping(tent)) {
                    return false;
                }
            }
            return true;
        }

        private static boolean arePlayersSleeping(ServerLevel level) {
            for (Player player : level.players()) {
                if (!player.isSpectator() && player.isAlive() && !player.isSleeping()) {
                    return false;
                }
            }
            return true;
        }

        @SubscribeEvent
        public static void onPlayerTeleportEnderPearl(final EntityTeleportEvent.EnderPearl event) {
            if (DynamicDimensionHelper.isInsideTent(event.getPlayer().level()) && NTConfig.CONFIG.RESTRICT_TELEPORT_IN_TENT.get()) {
                event.setCanceled(true);
                event.getPlayer().sendOverlayMessage(Component.translatable("tent.teleport.deny"));
            }
        }

        @SubscribeEvent
        public static void onPlayerTeleportChorusFruit(final EntityTeleportEvent.ItemConsumption event) {
            if (DynamicDimensionHelper.isInsideTent(event.getEntityLiving().level()) && NTConfig.CONFIG.RESTRICT_TELEPORT_IN_TENT.get()) {
                event.setCanceled(true);
                if (event.getEntityLiving() instanceof Player player) {
                    player.sendOverlayMessage(Component.translatable("tent.teleport.deny"));
                }
            }
        }
    }
}
