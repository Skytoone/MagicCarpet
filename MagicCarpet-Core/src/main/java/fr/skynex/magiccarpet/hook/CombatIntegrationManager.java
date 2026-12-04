package fr.skynex.magiccarpet.hook;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class CombatIntegrationManager {

    public static boolean isInExternalCombat(Player player) {
        if (player == null) return false;

        if (Bukkit.getPluginManager().isPluginEnabled("CombatLogX")) {
            try {
                Object plugin = Bukkit.getPluginManager().getPlugin("CombatLogX");
                Object manager = plugin.getClass().getMethod("getCombatManager").invoke(plugin);
                if ((boolean) manager.getClass().getMethod("isInCombat", Player.class).invoke(manager, player)) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }

        if (Bukkit.getPluginManager().isPluginEnabled("PvPManager")) {
            try {
                Object plugin = Bukkit.getPluginManager().getPlugin("PvPManager");
                Object ph = plugin.getClass().getMethod("getPlayerHandler").invoke(plugin);
                Object pvpPlayer = ph.getClass().getMethod("get", Player.class).invoke(ph, player);
                if (pvpPlayer != null && (boolean) pvpPlayer.getClass().getMethod("isInCombat").invoke(pvpPlayer)) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }

        if (Bukkit.getPluginManager().isPluginEnabled("DeluxeCombat")) {
            try {
                Class<?> apiClass = Class.forName("nl.marido.deluxecombat.api.DeluxeCombatAPI");
                Object api = apiClass.getDeclaredConstructor().newInstance();
                Method m = apiClass.getMethod("isInCombat", Player.class);
                if ((boolean) m.invoke(api, player)) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }

        return false;
    }
}
