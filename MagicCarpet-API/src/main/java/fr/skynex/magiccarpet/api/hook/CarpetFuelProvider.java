package fr.skynex.magiccarpet.api.hook;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@FunctionalInterface
public interface CarpetFuelProvider {
    double getEnergyValue(Player player, ItemStack item);
}
