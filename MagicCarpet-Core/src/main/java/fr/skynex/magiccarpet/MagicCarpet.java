package fr.skynex.magiccarpet;

import fr.skynex.magiccarpet.carpet.CarpetManager;
import fr.skynex.magiccarpet.command.CarpetCommand;
import fr.skynex.magiccarpet.gui.CarpetGUI;
import fr.skynex.magiccarpet.listener.PlayerListener;
import org.bstats.bukkit.Metrics;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.Registry;
import org.bukkit.Sound;

import java.io.File;
import java.util.logging.Logger;

public final class MagicCarpet extends JavaPlugin {

    private static MagicCarpet instance;
    public static NamespacedKey KEY_ACTIVE;
    public static NamespacedKey KEY_MATERIAL;
    public static NamespacedKey KEY_PARTICLE;
    public static NamespacedKey KEY_GLOW_COLOR;
    public static NamespacedKey KEY_ENERGY;
    public static NamespacedKey KEY_CUSTOM_MODEL_DATA;
    public static NamespacedKey KEY_MOTOR_LEVEL;
    public static NamespacedKey KEY_BATTERY_LEVEL;
    public static NamespacedKey KEY_EXHAUST_LEVEL;
    public static NamespacedKey KEY_CABIN_LEVEL;
    public static NamespacedKey KEY_BAG_LEVEL;
    public static NamespacedKey KEY_BAG_DATA;
    public static NamespacedKey KEY_LIGHT_LEVEL;
    public static NamespacedKey KEY_MAGNET_LEVEL;
    public static NamespacedKey KEY_SOLAR_LEVEL;
    public static NamespacedKey KEY_CUSTOM_ITEM_ID;
    public static NamespacedKey KEY_ROLLED_CARPET;
    public static NamespacedKey KEY_SPEED_BONUS;
    
    private final Logger log = getLogger();
    private CarpetManager carpetManager;
    private fr.skynex.magiccarpet.carpet.ParkedCarpetManager parkedCarpetManager;
    private PlayerListener playerListener;
    private CarpetGUI carpetGUI;
    private fr.skynex.magiccarpet.gui.WorkshopGUI workshopGUI;
    private fr.skynex.magiccarpet.gui.CarpetBagGUI carpetBagGUI;
    private fr.skynex.magiccarpet.race.RaceManager raceManager;
    private fr.skynex.magiccarpet.item.CarpetItemManager carpetItemManager;
    
    // Custom Configurations
    private FileConfiguration messagesConfig;
    private FileConfiguration guiConfig;
    private CarpetConfig carpetConfig;
    
    private boolean worldGuardEnabled = false;
    private net.milkbowl.vault.economy.Economy economy = null;

    @Override
    public void onEnable() {
        instance = this;
        
        KEY_ACTIVE = new NamespacedKey(this, "active");
        KEY_MATERIAL = new NamespacedKey(this, "material");
        KEY_PARTICLE = new NamespacedKey(this, "particle");
        KEY_GLOW_COLOR = new NamespacedKey(this, "glow_color");
        KEY_ENERGY = new NamespacedKey(this, "energy");
        KEY_CUSTOM_MODEL_DATA = new NamespacedKey(this, "custom_model_data");
        KEY_MOTOR_LEVEL = new NamespacedKey(this, "motor_level");
        KEY_BATTERY_LEVEL = new NamespacedKey(this, "battery_level");
        KEY_EXHAUST_LEVEL = new NamespacedKey(this, "exhaust_level");
        KEY_CABIN_LEVEL = new NamespacedKey(this, "cabin_level");
        KEY_BAG_LEVEL = new NamespacedKey(this, "bag_level");
        KEY_BAG_DATA = new NamespacedKey(this, "bag_data");
        KEY_LIGHT_LEVEL = new NamespacedKey(this, "light_level");
        KEY_MAGNET_LEVEL = new NamespacedKey(this, "magnet_level");
        KEY_SOLAR_LEVEL = new NamespacedKey(this, "solar_level");
        KEY_CUSTOM_ITEM_ID = new NamespacedKey(this, "custom_item_id");
        KEY_ROLLED_CARPET = new NamespacedKey(this, "rolled_carpet");
        KEY_SPEED_BONUS = new NamespacedKey(this, "speed_bonus");

        // Detect WorldGuard integration
        if (getServer().getPluginManager().getPlugin("WorldGuard") != null) {
            this.worldGuardEnabled = true;
            log.info("WorldGuard hook successfully established for region protection!");
        }

        // Setup Economy
        setupEconomy();

        // Load and update configuration files
        saveDefaultConfig();
        ConfigUpdater.update(this, "config.yml", new File(getDataFolder(), "config.yml"));
        reloadConfig();
        
        this.carpetConfig = new CarpetConfig();
        this.carpetConfig.load(getConfig());
        
        loadCustomConfigs();

        this.carpetManager = new CarpetManager(this);
        this.parkedCarpetManager = new fr.skynex.magiccarpet.carpet.ParkedCarpetManager(this);
        this.parkedCarpetManager.loadParkedCarpets();

        // Register listeners
        this.playerListener = new PlayerListener(this);
        getServer().getPluginManager().registerEvents(this.playerListener, this);

        this.carpetGUI = new CarpetGUI();
        getServer().getPluginManager().registerEvents(this.carpetGUI, this);

        this.workshopGUI = new fr.skynex.magiccarpet.gui.WorkshopGUI(this);
        getServer().getPluginManager().registerEvents(this.workshopGUI, this);

        this.carpetBagGUI = new fr.skynex.magiccarpet.gui.CarpetBagGUI();
        getServer().getPluginManager().registerEvents(this.carpetBagGUI, this);

        this.raceManager = new fr.skynex.magiccarpet.race.RaceManager(this);

        this.carpetItemManager = new fr.skynex.magiccarpet.item.CarpetItemManager(this);
        getServer().getPluginManager().registerEvents(this.carpetItemManager, this);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new fr.skynex.magiccarpet.hook.MagicCarpetPAPIExpansion(this).register();
            log.info("PlaceholderAPI expansion (%magiccarpet_...) registered!");
        }

        fr.skynex.magiccarpet.api.MagicCarpetProvider.setInstance(new fr.skynex.magiccarpet.api.impl.MagicCarpetAPIImpl(this));

        // Register commands
        if (getCommand("magiccarpet") != null) {
            CarpetCommand cmd = new CarpetCommand();
            getCommand("magiccarpet").setExecutor(cmd);
            getCommand("magiccarpet").setTabCompleter(cmd);
        }

        // bStats
        int pluginId = 31269;
        new Metrics(this, pluginId);

        log.info("====================================");
        log.info("   MagicCarpet has been enabled!       ");
        log.info("   Version: " + getPluginMeta().getVersion());
        log.info("====================================");
    }

    @Override
    public void onDisable() {
        if (carpetManager != null) {
            carpetManager.cleanup();
        }
        if (parkedCarpetManager != null) {
            parkedCarpetManager.cleanup();
        }
        if (raceManager != null) {
            raceManager.cleanup();
        }
        fr.skynex.magiccarpet.api.MagicCarpetProvider.setInstance(null);
        log.info("MagicCarpet has been disabled.");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            log.warning("Vault not found! Upgrades will be free.");
            return false;
        }
        org.bukkit.plugin.RegisteredServiceProvider<net.milkbowl.vault.economy.Economy> rsp = getServer().getServicesManager().getRegistration(net.milkbowl.vault.economy.Economy.class);
        if (rsp == null) {
            log.warning("No economy provider found! Upgrades will be free.");
            return false;
        }
        this.economy = rsp.getProvider();
        log.info("Vault economy integration initialized successfully!");
        return this.economy != null;
    }

    public net.milkbowl.vault.economy.Economy getEconomy() {
        return economy;
    }

    public fr.skynex.magiccarpet.carpet.ParkedCarpetManager getParkedCarpetManager() {
        return parkedCarpetManager;
    }

    public fr.skynex.magiccarpet.gui.WorkshopGUI getWorkshopGUI() {
        return workshopGUI;
    }

    public fr.skynex.magiccarpet.gui.CarpetBagGUI getCarpetBagGUI() {
        return carpetBagGUI;
    }

    public fr.skynex.magiccarpet.race.RaceManager getRaceManager() {
        return raceManager;
    }

    public fr.skynex.magiccarpet.item.CarpetItemManager getCarpetItemManager() {
        return carpetItemManager;
    }

    public CarpetManager getCarpetManager() {
        return carpetManager;
    }

    public PlayerListener getPlayerListener() {
        return playerListener;
    }

    public CarpetGUI getCarpetGUI() {
        return carpetGUI;
    }

    public FileConfiguration getMessagesConfig() {
        return messagesConfig;
    }

    public FileConfiguration getGuiConfig() {
        return guiConfig;
    }

    public void loadCustomConfigs() {
        File messagesFile = new File(getDataFolder(), "messages.yml");
        ConfigUpdater.update(this, "messages.yml", messagesFile);
        this.messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);

        File guiFile = new File(getDataFolder(), "gui.yml");
        ConfigUpdater.update(this, "gui.yml", guiFile);
        this.guiConfig = YamlConfiguration.loadConfiguration(guiFile);
    }

    public void reloadAll() {
        super.reloadConfig();
        if (this.carpetConfig != null) {
            this.carpetConfig.load(getConfig());
        }
        loadCustomConfigs();
        // Notify GUI to reload data
        if (carpetGUI != null) {
            carpetGUI.reloadFromConfig();
        }
    }

    public CarpetConfig getCarpetConfig() {
        return carpetConfig;
    }

    public static MagicCarpet getInstance() {
        return instance;
    }

    public boolean isWorldGuardEnabled() {
        return worldGuardEnabled;
    }

    @SuppressWarnings("deprecation")
    public Sound parseSound(String soundStr) {
        if (soundStr == null || soundStr.isEmpty()) return null;
        
        String cleanStr = soundStr.trim();
        String name = cleanStr.toLowerCase();
        
        // 1. Direct NamespacedKey lookup (e.g. "minecraft:entity.firework_rocket.blast")
        if (name.contains(":")) {
            NamespacedKey key = NamespacedKey.fromString(name);
            if (key != null) {
                Sound sound = Registry.SOUND_EVENT.get(key);
                if (sound != null) return sound;
            }
        }
        
        // 2. Minecraft default dot notation lookup (e.g. "entity.firework_rocket.blast")
        NamespacedKey mcKey = NamespacedKey.minecraft(name);
        Sound mcSound = Registry.SOUND_EVENT.get(mcKey);
        if (mcSound != null) return mcSound;

        // 3. Minecraft dot replacement for enum format (e.g. "entity_firework_rocket_blast" -> "entity.firework_rocket.blast")
        if (name.contains("_")) {
            NamespacedKey convertedKey = NamespacedKey.minecraft(name.replace('_', '.'));
            Sound convertedSound = Registry.SOUND_EVENT.get(convertedKey);
            if (convertedSound != null) return convertedSound;
        }
        
        // 4. Legacy Bukkit Enum fallback (e.g. "BLOCK_NOTE_BLOCK_PLING")
        try {
            return Sound.valueOf(cleanStr.toUpperCase());
        } catch (IllegalArgumentException ignored) {}
        
        return null;
    }
}
