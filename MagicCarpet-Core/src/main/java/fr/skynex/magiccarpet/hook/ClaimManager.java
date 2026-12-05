package fr.skynex.magiccarpet.hook;

import fr.skynex.magiccarpet.MagicCarpet;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

public class ClaimManager {

    public static boolean isFlightAllowed(Player player, Location loc) {
        if (player == null || loc == null || loc.getWorld() == null) return true;
        if (fr.skynex.magiccarpet.api.MagicCarpetProvider.isReady()
                && fr.skynex.magiccarpet.api.MagicCarpetProvider.get() instanceof fr.skynex.magiccarpet.api.impl.MagicCarpetAPIImpl api) {
            for (fr.skynex.magiccarpet.api.hook.FlightCondition cond : api.getFlightConditions()) {
                try {
                    if (!cond.canFly(player, loc)) return false;
                } catch (Throwable ignored) {}
            }
        }
        if (player.hasPermission("magiccarpet.bypass.claims")) return true;

        if (MagicCarpet.getInstance().isWorldGuardEnabled()) {
            if (!WorldGuardHook.isFlightAllowed(player, loc)) return false;
        }

        if (Bukkit.getPluginManager().isPluginEnabled("GriefPrevention")) {
            try {
                Class<?> gpClass = Class.forName("me.ryanhamshire.GriefPrevention.GriefPrevention");
                Object gp = gpClass.getField("instance").get(null);
                Object dataStore = gpClass.getField("dataStore").get(gp);
                Object claim = dataStore.getClass().getMethod("getClaimAt", Location.class, boolean.class, Class.forName("me.ryanhamshire.GriefPrevention.Claim"))
                        .invoke(dataStore, loc, false, null);
                if (claim != null) {
                    Object reason = claim.getClass().getMethod("allowBuild", Player.class, org.bukkit.Material.class)
                            .invoke(claim, player, org.bukkit.Material.AIR);
                    if (reason != null) return false;
                }
            } catch (Throwable ignored) {}
        }

        if (Bukkit.getPluginManager().isPluginEnabled("Lands")) {
            try {
                Class<?> apiClass = Class.forName("me.angeschossen.lands.api.LandsIntegration");
                Object api = apiClass.getMethod("of", org.bukkit.plugin.Plugin.class).invoke(null, MagicCarpet.getInstance());
                Object landWorld = apiClass.getMethod("getWorld", org.bukkit.World.class).invoke(api, loc.getWorld());
                if (landWorld != null) {
                    Object area = landWorld.getClass().getMethod("getArea", Location.class).invoke(landWorld, loc);
                    if (area != null) {
                        boolean trusted = (boolean) area.getClass().getMethod("isTrusted", UUID.class).invoke(area, player.getUniqueId());
                        if (!trusted) return false;
                    }
                }
            } catch (Throwable ignored) {}
        }

        if (Bukkit.getPluginManager().isPluginEnabled("Towny")) {
            try {
                Class<?> apiClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI");
                Object api = apiClass.getMethod("getInstance").invoke(null);
                Object town = apiClass.getMethod("getTown", Location.class).invoke(api, loc);
                if (town != null) {
                    Object res = apiClass.getMethod("getResident", Player.class).invoke(api, player);
                    Object resTown = res != null ? res.getClass().getMethod("getTownOrNull").invoke(res) : null;
                    if (!town.equals(resTown)) return false;
                }
            } catch (Throwable ignored) {}
        }

        if (Bukkit.getPluginManager().isPluginEnabled("SuperiorSkyblock2")) {
            try {
                Class<?> apiClass = Class.forName("com.bgsoftware.superiorskyblock.api.SuperiorSkyblockAPI");
                Object island = apiClass.getMethod("getIslandAt", Location.class).invoke(null, loc);
                if (island != null) {
                    Object sPlayer = apiClass.getMethod("getPlayer", Player.class).invoke(null, player);
                    boolean member = (boolean) island.getClass().getMethod("isMember", sPlayer.getClass()).invoke(island, sPlayer);
                    if (!member) return false;
                }
            } catch (Throwable ignored) {}
        }

        if (Bukkit.getPluginManager().isPluginEnabled("BentoBox")) {
            try {
                Class<?> bbClass = Class.forName("world.bentobox.bentobox.BentoBox");
                Object bb = bbClass.getMethod("getInstance").invoke(null);
                Object im = bbClass.getMethod("getIslands").invoke(bb);
                @SuppressWarnings("unchecked")
                Optional<?> opt = (Optional<?>) im.getClass().getMethod("getIslandAt", Location.class).invoke(im, loc);
                if (opt.isPresent()) {
                    Object island = opt.get();
                    boolean inTeam = (boolean) island.getClass().getMethod("inTeam", UUID.class).invoke(island, player.getUniqueId());
                    if (!inTeam) return false;
                }
            } catch (Throwable ignored) {}
        }

        if (Bukkit.getPluginManager().isPluginEnabled("PlotSquared")) {
            try {
                Class<?> locClass = Class.forName("com.plotsquared.core.location.Location");
                Method at = locClass.getMethod("at", String.class, int.class, int.class, int.class);
                Object pLoc = at.invoke(null, loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                Object plot = pLoc.getClass().getMethod("getOwnedPlot").invoke(pLoc);
                if (plot != null) {
                    boolean added = (boolean) plot.getClass().getMethod("isAdded", UUID.class).invoke(plot, player.getUniqueId());
                    if (!added) return false;
                }
            } catch (Throwable ignored) {}
        }

        return true;
    }
}
