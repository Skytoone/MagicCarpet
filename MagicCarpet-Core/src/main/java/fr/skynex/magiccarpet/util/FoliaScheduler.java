package fr.skynex.magiccarpet.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public class FoliaScheduler {
    private static final boolean IS_FOLIA;

    static {
        boolean folia = false;
        try {
            Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");
            folia = true;
        } catch (ClassNotFoundException ignored) {
        }
        IS_FOLIA = folia;
    }

    public static boolean isFolia() {
        return IS_FOLIA;
    }

    public static void runLater(Plugin plugin, Entity entity, Runnable task, long delayTicks) {
        if (IS_FOLIA) {
            if (entity != null && entity.isValid()) {
                entity.getScheduler().runDelayed(plugin, t -> task.run(), null, delayTicks);
            } else {
                Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> task.run(), delayTicks);
            }
        } else {
            Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        }
    }

    public static void runLaterGlobal(Plugin plugin, Runnable task, long delayTicks) {
        if (IS_FOLIA) {
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> task.run(), delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        }
    }

    public interface RepeatingTask {
        void cancel();
    }

    public static RepeatingTask runTimer(Plugin plugin, Entity entity, Runnable task, long delayTicks,
            long periodTicks) {
        if (IS_FOLIA) {
            long initialDelay = Math.max(1, delayTicks);
            long period = Math.max(1, periodTicks);
            if (entity != null && entity.isValid()) {
                io.papermc.paper.threadedregions.scheduler.ScheduledTask scheduledTask = entity.getScheduler()
                        .runAtFixedRate(plugin, t -> task.run(), null, initialDelay, period);
                return () -> scheduledTask.cancel();
            } else {
                io.papermc.paper.threadedregions.scheduler.ScheduledTask scheduledTask = Bukkit
                        .getGlobalRegionScheduler().runAtFixedRate(plugin, t -> task.run(), initialDelay, period);
                return () -> scheduledTask.cancel();
            }
        } else {
            BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
            return () -> bukkitTask.cancel();
        }
    }
}
