package fr.skynex.magiccarpet.api;

import fr.skynex.magiccarpet.api.hook.CarpetFuelProvider;
import fr.skynex.magiccarpet.api.hook.CarpetModelResolver;
import fr.skynex.magiccarpet.api.hook.FlightCondition;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;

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

    void registerFlightCondition(FlightCondition condition);

    void registerFuelProvider(CarpetFuelProvider provider);

    void registerModelResolver(CarpetModelResolver resolver);

    void setSpeedMultiplier(Player player, float multiplier);

    float getSpeedMultiplier(Player player);

    void setStyle(Player player, Material material, int customModelData, Particle particle, Color glowColor);

    void triggerBoost(Player player);

    void triggerRoll(Player player);

    void triggerHorn(Player player);

    void followPlayer(Player follower, Player target);

    void stopFollowing(Player player);

    boolean isInRace(Player player);

    boolean startRace(Player player, String trackName);

    void stopRace(Player player);

    Map<String, Long> getRaceLeaderboard(String trackName);

    int getParkedCarpetCount(UUID owner);

    int unparkAll(UUID owner);
}
