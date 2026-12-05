package fr.skynex.magiccarpet.api.impl;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.api.MagicCarpetAPI;
import fr.skynex.magiccarpet.api.hook.CarpetFuelProvider;
import fr.skynex.magiccarpet.api.hook.CarpetModelResolver;
import fr.skynex.magiccarpet.api.hook.FlightCondition;
import fr.skynex.magiccarpet.carpet.CarpetSession;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class MagicCarpetAPIImpl implements MagicCarpetAPI {

    private final MagicCarpet plugin;
    private final List<FlightCondition> flightConditions = new CopyOnWriteArrayList<>();
    private final List<CarpetFuelProvider> fuelProviders = new CopyOnWriteArrayList<>();
    private final List<CarpetModelResolver> modelResolvers = new CopyOnWriteArrayList<>();
    private final Map<UUID, Float> speedMultipliers = new ConcurrentHashMap<>();

    public MagicCarpetAPIImpl(MagicCarpet plugin) {
        this.plugin = plugin;
    }

    public List<FlightCondition> getFlightConditions() { return flightConditions; }
    public List<CarpetFuelProvider> getFuelProviders() { return fuelProviders; }
    public List<CarpetModelResolver> getModelResolvers() { return modelResolvers; }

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

    @Override
    public void registerFlightCondition(FlightCondition condition) {
        if (condition != null) flightConditions.add(condition);
    }

    @Override
    public void unregisterFlightCondition(FlightCondition condition) {
        if (condition != null) flightConditions.remove(condition);
    }

    @Override
    public void registerFuelProvider(CarpetFuelProvider provider) {
        if (provider != null) fuelProviders.add(provider);
    }

    @Override
    public void unregisterFuelProvider(CarpetFuelProvider provider) {
        if (provider != null) fuelProviders.remove(provider);
    }

    @Override
    public void registerModelResolver(CarpetModelResolver resolver) {
        if (resolver != null) modelResolvers.add(resolver);
    }

    @Override
    public void unregisterModelResolver(CarpetModelResolver resolver) {
        if (resolver != null) modelResolvers.remove(resolver);
    }

    @Override
    public void setSpeedMultiplier(Player player, float multiplier) {
        if (player == null) return;
        if (multiplier == 1.0f) {
            speedMultipliers.remove(player.getUniqueId());
        } else {
            speedMultipliers.put(player.getUniqueId(), Math.max(0.1f, Math.min(3.0f, multiplier)));
        }
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) s.refreshSpeed(player);
    }

    @Override
    public float getSpeedMultiplier(Player player) {
        return player != null ? speedMultipliers.getOrDefault(player.getUniqueId(), 1.0f) : 1.0f;
    }

    @Override
    public void setStyle(Player player, Material material, int customModelData, Particle particle, Color glowColor) {
        if (player == null) return;
        if (material != null) {
            player.getPersistentDataContainer().set(MagicCarpet.KEY_MATERIAL, PersistentDataType.STRING, material.name());
            plugin.getCarpetManager().setPlayerPreferredMaterial(player.getUniqueId(), material);
        }
        if (customModelData > 0) {
            player.getPersistentDataContainer().set(MagicCarpet.KEY_CUSTOM_MODEL_DATA, PersistentDataType.INTEGER, customModelData);
        } else {
            player.getPersistentDataContainer().remove(MagicCarpet.KEY_CUSTOM_MODEL_DATA);
        }
        if (particle != null) {
            player.getPersistentDataContainer().set(MagicCarpet.KEY_PARTICLE, PersistentDataType.STRING, particle.name());
        }
        if (glowColor != null) {
            String hex = String.format("#%02X%02X%02X", glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue());
            player.getPersistentDataContainer().set(MagicCarpet.KEY_GLOW_COLOR, PersistentDataType.STRING, hex);
        }
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) {
            s.reloadVisualFromContainer();
            s.reloadParticleFromContainer();
            s.reloadGlowFromContainer();
        }
    }

    @Override
    public void triggerBoost(Player player) {
        if (player == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) s.triggerBoost();
    }

    @Override
    public void triggerRoll(Player player) {
        if (player == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) s.triggerRoll();
    }

    @Override
    public void triggerHorn(Player player) {
        if (player == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) s.triggerHorn();
    }

    @Override
    public void followPlayer(Player follower, Player target) {
        if (follower == null || target == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(follower.getUniqueId());
        if (s != null) s.startFollow(target.getUniqueId());
    }

    @Override
    public void stopFollowing(Player player) {
        if (player == null) return;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (s != null) s.stopFollow();
    }

    @Override
    public boolean isInRace(Player player) {
        return player != null && plugin.getRaceManager().isInRace(player);
    }

    @Override
    public boolean startRace(Player player, String trackName) {
        return player != null && trackName != null && plugin.getRaceManager().startRace(player, trackName);
    }

    @Override
    public void stopRace(Player player) {
        if (player != null) plugin.getRaceManager().stopRace(player, false);
    }

    @Override
    public Map<String, Long> getRaceLeaderboard(String trackName) {
        return plugin.getRaceManager().getRaceLeaderboard(trackName);
    }

    @Override
    public int getParkedCarpetCount(UUID owner) {
        return plugin.getParkedCarpetManager().getParkedCarpetCount(owner);
    }

    @Override
    public int unparkAll(UUID owner) {
        return plugin.getParkedCarpetManager().unparkAll(owner);
    }

    @Override
    public Set<UUID> getActivePilots() {
        return plugin.getCarpetManager().getActivePilots();
    }

    @Override
    public Location getCarpetLocation(Player player) {
        if (player == null) return null;
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        return s != null ? s.getCarpetLocation() : null;
    }

    @Override
    public List<UUID> getPassengers(Player player) {
        if (player == null) return Collections.emptyList();
        CarpetSession s = plugin.getCarpetManager().getSession(player.getUniqueId());
        return s != null ? Collections.unmodifiableList(s.getPassengerUUIDs()) : Collections.emptyList();
    }

    @Override
    public Set<String> getRaceTracks() {
        return Collections.unmodifiableSet(plugin.getRaceManager().getTrackNames());
    }

    @Override
    public void openBag(Player player) {
        if (player != null) plugin.getCarpetBagGUI().open(player);
    }
}
