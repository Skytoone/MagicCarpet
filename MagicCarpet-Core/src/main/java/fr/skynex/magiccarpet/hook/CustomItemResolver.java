package fr.skynex.magiccarpet.hook;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

public class CustomItemResolver {

    public static ItemStack resolve(String id) {
        if (id == null) return null;
        if (fr.skynex.magiccarpet.api.MagicCarpetProvider.isReady()
                && fr.skynex.magiccarpet.api.MagicCarpetProvider.get() instanceof fr.skynex.magiccarpet.api.impl.MagicCarpetAPIImpl api) {
            for (fr.skynex.magiccarpet.api.hook.CarpetModelResolver r : api.getModelResolvers()) {
                try {
                    ItemStack res = r.resolveModel(id);
                    if (res != null) return res;
                } catch (Throwable ignored) {}
            }
        }
        if (!id.contains(":")) return null;
        String[] parts = id.split(":", 2);
        String ns = parts[0].toLowerCase();
        String itemId = parts[1];

        if (ns.equals("nexo") && Bukkit.getPluginManager().isPluginEnabled("Nexo")) {
            try {
                Class<?> cls = Class.forName("com.nexomc.nexo.api.NexoItems");
                Object builder = cls.getMethod("itemFromId", String.class).invoke(null, itemId);
                if (builder != null) {
                    return (ItemStack) builder.getClass().getMethod("build").invoke(builder);
                }
            } catch (Throwable ignored) {}
        } else if (ns.equals("oraxen") && Bukkit.getPluginManager().isPluginEnabled("Oraxen")) {
            try {
                Class<?> cls = Class.forName("io.th0rgal.oraxen.api.OraxenItems");
                Object builder = cls.getMethod("getItemById", String.class).invoke(null, itemId);
                if (builder != null) {
                    return (ItemStack) builder.getClass().getMethod("build").invoke(builder);
                }
            } catch (Throwable ignored) {}
        } else if (ns.equals("itemsadder") && Bukkit.getPluginManager().isPluginEnabled("ItemsAdder")) {
            try {
                Class<?> cls = Class.forName("dev.lone.itemsadder.api.CustomStack");
                Method m = cls.getMethod("getInstance", String.class);
                Object cs = m.invoke(null, itemId);
                if (cs != null) {
                    return (ItemStack) cs.getClass().getMethod("getItemStack").invoke(cs);
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }
}
