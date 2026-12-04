package fr.skynex.magiccarpet.api.impl;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.api.MagicCarpetAPI;
import fr.skynex.magiccarpet.carpet.CarpetSession;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class MagicCarpetAPIImpl implements MagicCarpetAPI {

    private final MagicCarpet plugin;

    public MagicCarpetAPIImpl(MagicCarpet plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean isCarpetActive(Player player) {
        if (player == null) return false;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        return s != null && s.isActive();
    }

    @Override
    public void toggleCarpet(Player player) {
        if (player != null) {
            plugin.getCarpetManager().toggleCarpet(player);
        }
    }

    @Override
    public double getEnergy(Player player) {
        if (player == null) return 0.0;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) return s.getCurrentEnergy();
        return player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, 100.0);
    }

    @Override
    public void setEnergy(Player player, double energy) {
        if (player == null) return;
        double clamped = Math.max(0.0, energy);
        player.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, clamped);
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) {
            s.addEnergy(clamped - s.getCurrentEnergy());
        }
    }

    @Override
    public void addEnergy(Player player, double amount) {
        if (player == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) {
            s.addEnergy(amount);
        } else {
            double cur = getEnergy(player);
            player.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, Math.max(0.0, cur + amount));
        }
    }

    @Override
    public int getMotorLevel(Player player) {
        return player != null ? player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL, PersistentDataType.INTEGER, 1) : 1;
    }

    @Override
    public int getBatteryLevel(Player player) {
        return player != null ? player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BATTERY_LEVEL, PersistentDataType.INTEGER, 1) : 1;
    }

    @Override
    public int getExhaustLevel(Player player) {
        return player != null ? player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_EXHAUST_LEVEL, PersistentDataType.INTEGER, 1) : 1;
    }

    @Override
    public int getCabinLevel(Player player) {
        return player != null ? player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_CABIN_LEVEL, PersistentDataType.INTEGER, 1) : 1;
    }

    @Override
    public int getBagLevel(Player player) {
        return player != null ? player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BAG_LEVEL, PersistentDataType.INTEGER, 0) : 0;
    }

    @Override
    public boolean isAutopilotActive(Player player) {
        if (player == null) return false;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        return s != null && s.isAutopilotActive();
    }

    @Override
    public void startAutopilot(Player player, Location target) {
        if (player == null || target == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) s.startAutopilot(target);
    }

    @Override
    public void stopAutopilot(Player player) {
        if (player == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) s.stopAutopilot();
    }

    @Override
    public ItemStack createRolledCarpet(Material styleMaterial, float speedBonus, String displayName) {
        return plugin.getCarpetItemManager().createRolledCarpet(styleMaterial, speedBonus, displayName);
    }
}
