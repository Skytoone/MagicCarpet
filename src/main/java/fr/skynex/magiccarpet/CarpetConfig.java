package fr.skynex.magiccarpet;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;

public class CarpetConfig {

    public float walkSpeed;
    public List<String> disabledWorlds;
    
    public boolean enableCombatTag;
    public int combatDuration;
    
    public int animationTicks;
    
    public double defaultSize;
    public String defaultMaterial;
    public boolean enableGlow;
    public String glowColor;
    
    public boolean allowHover;
    public boolean allowFallDamagePrevent;
    
    // Fuel/Energy
    public boolean energyEnabled;
    public double maxEnergy;
    public double energyDrainPerSecond;
    public double energyDrainWhileStationary;
    public String energySoundCharge;
    public String energySoundDepleted;
    public Map<Material, Double> chargeItems = new HashMap<>();
    
    public String energyBossBarTitle;
    public String energyBossBarColor;
    public String energyBossBarStyle;
    
    // Limits
    public double limitsMaxHeight;
    public double limitsMinHeight;
    public boolean limitsSafeLogoutTeleport;
    public int limitsIdleDespawnSeconds;
    
    // Hooks
    public boolean hooksWorldGuardRespectFlyFlag;
    public List<String> hooksWorldGuardBlockedRegions;
    
    // Cooldowns
    public int cooldownsSummonCooldown;
    
    // Rendering
    public boolean renderingForceFullBrightness;
    public double renderingVerticalOffset;
    
    // Features
    public double autopilotEnergyDrainMultiplier;
    public double autopilotSpeed;
    
    public double acrobaticsBoostEnergyCost;
    public double acrobaticsBoostSpeedIncrease;
    public double acrobaticsBoostDurationSeconds;
    public double acrobaticsBoostCooldownSeconds;
    public double acrobaticsRollCooldownSeconds;
    
    public int cabinUpgradeCostLevel2;
    public int cabinUpgradeCostLevel3;
    public int cabinUpgradeCostLevel4;

    public void load(FileConfiguration config) {
        this.walkSpeed = (float) config.getDouble("walk-speed", 0.35);
        this.disabledWorlds = config.getStringList("disabled-worlds");
        if (this.disabledWorlds == null) this.disabledWorlds = new ArrayList<>();
        
        this.enableCombatTag = config.getBoolean("enable-combat-tag", true);
        this.combatDuration = config.getInt("combat-duration", 10);
        
        this.animationTicks = config.getInt("animation-ticks", 10);
        
        this.defaultSize = config.getDouble("default-size", 3.0);
        this.defaultMaterial = config.getString("default-material", "BLUE_STAINED_GLASS");
        this.enableGlow = config.getBoolean("enable-glow", true);
        this.glowColor = config.getString("glow-color", "#00FFFF");
        
        this.allowHover = config.getBoolean("allow-hover", true);
        this.allowFallDamagePrevent = config.getBoolean("allow-fall-damage-prevent", true);
        
        // Energy
        this.energyEnabled = config.getBoolean("energy.enabled", false);
        this.maxEnergy = config.getDouble("energy.max-energy", 100.0);
        this.energyDrainPerSecond = config.getDouble("energy.drain-per-second", 1.0);
        this.energyDrainWhileStationary = config.getDouble("energy.drain-while-stationary", 0.2);
        this.energySoundCharge = config.getString("energy.sound-charge", "ENTITY_FIREWORK_ROCKET_BLAST");
        this.energySoundDepleted = config.getString("energy.sound-depleted", "ENTITY_ITEM_BREAK");
        
        this.chargeItems.clear();
        org.bukkit.configuration.ConfigurationSection chargeSection = config.getConfigurationSection("energy.charge-items");
        if (chargeSection != null) {
            for (String key : chargeSection.getKeys(false)) {
                try {
                    Material mat = Material.valueOf(key.toUpperCase());
                    double energy = chargeSection.getDouble(key, 25.0);
                    this.chargeItems.put(mat, energy);
                } catch (Exception ignored) {}
            }
        }
        
        this.energyBossBarTitle = config.getString("energy.boss-bar.title", "&d&l⚡ Magic Carpet Energy: &f<energy>%");
        this.energyBossBarColor = config.getString("energy.boss-bar.color", "PINK");
        this.energyBossBarStyle = config.getString("energy.boss-bar.style", "SOLID");
        
        // Limits
        this.limitsMaxHeight = config.getDouble("limits.max-height", 320.0);
        this.limitsMinHeight = config.getDouble("limits.min-height", -64.0);
        this.limitsSafeLogoutTeleport = config.getBoolean("limits.safe-logout-teleport", true);
        this.limitsIdleDespawnSeconds = config.getInt("limits.idle-despawn-seconds", 300);
        
        // Hooks
        this.hooksWorldGuardRespectFlyFlag = config.getBoolean("hooks.worldguard.respect-fly-flag", true);
        this.hooksWorldGuardBlockedRegions = config.getStringList("hooks.worldguard.blocked-regions");
        if (this.hooksWorldGuardBlockedRegions == null) this.hooksWorldGuardBlockedRegions = new ArrayList<>();
        
        // Cooldowns
        this.cooldownsSummonCooldown = config.getInt("cooldowns.summon-cooldown", 3);
        
        // Rendering
        this.renderingForceFullBrightness = config.getBoolean("rendering.force-full-brightness", true);
        this.renderingVerticalOffset = config.getDouble("rendering.vertical-offset", -0.05);
        
        // Features
        this.autopilotEnergyDrainMultiplier = config.getDouble("features.autopilot.energy-drain-multiplier", 1.5);
        this.autopilotSpeed = config.getDouble("features.autopilot.speed", 0.2);
        
        this.acrobaticsBoostEnergyCost = config.getDouble("features.acrobatics.boost-energy-cost", 20.0);
        this.acrobaticsBoostSpeedIncrease = config.getDouble("features.acrobatics.boost-speed-increase", 0.3);
        this.acrobaticsBoostDurationSeconds = config.getDouble("features.acrobatics.boost-duration-seconds", 3.0);
        this.acrobaticsBoostCooldownSeconds = config.getDouble("features.acrobatics.boost-cooldown-seconds", 10.0);
        this.acrobaticsRollCooldownSeconds = config.getDouble("features.acrobatics.roll-cooldown-seconds", 5.0);
        
        this.cabinUpgradeCostLevel2 = config.getInt("features.cabin.upgrade-costs.level-2", 5000);
        this.cabinUpgradeCostLevel3 = config.getInt("features.cabin.upgrade-costs.level-3", 15000);
        this.cabinUpgradeCostLevel4 = config.getInt("features.cabin.upgrade-costs.level-4", 30000);
    }
}
