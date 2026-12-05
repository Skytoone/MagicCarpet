package fr.skynex.magiccarpet.api.hook;

import org.bukkit.inventory.ItemStack;

@FunctionalInterface
public interface CarpetModelResolver {
    ItemStack resolveModel(String id);
}
