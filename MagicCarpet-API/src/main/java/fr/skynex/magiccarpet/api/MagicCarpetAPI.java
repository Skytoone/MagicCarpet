package fr.skynex.magiccarpet.api;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public interface MagicCarpetAPI {

    boolean isCarpetActive(Player player);

    void toggleCarpet(Player player);

    double getEnergy(Player player);

    void setEnergy(Player player, double energy);

    void addEnergy(Player player, double amount);

    int getMotorLevel(Player player);

    int getBatteryLevel(Player player);

    int getExhaustLevel(Player player);

    int getCabinLevel(Player player);

    int getBagLevel(Player player);

    boolean isAutopilotActive(Player player);

    void startAutopilot(Player player, Location target);

    void stopAutopilot(Player player);

    ItemStack createRolledCarpet(Material styleMaterial, float speedBonus, String displayName);
}
