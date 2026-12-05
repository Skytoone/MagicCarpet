package fr.skynex.magiccarpet.carpet;

import fr.skynex.magiccarpet.MagicCarpet;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ParkedCarpetManager {

    private final MagicCarpet plugin;
    private final Map<UUID, ParkedCarpet> parkedCarpets = new ConcurrentHashMap<>();
    private final File dataFile;
    private FileConfiguration config;

    public ParkedCarpetManager(MagicCarpet plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "parked_carpets.yml");
    }

    public void loadParkedCarpets() {
        if (!dataFile.exists()) {
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create parked_carpets.yml: " + e.getMessage());
            }
        }
        this.config = YamlConfiguration.loadConfiguration(dataFile);
        parkedCarpets.clear();

        if (config.contains("carpets")) {
            for (String key : config.getConfigurationSection("carpets").getKeys(false)) {
                try {
                    UUID id = UUID.fromString(key);
                    UUID ownerUuid = UUID.fromString(config.getString("carpets." + key + ".ownerUuid"));
                    String ownerName = config.getString("carpets." + key + ".ownerName");
                    
                    String worldName = config.getString("carpets." + key + ".location.world");
                    double x = config.getDouble("carpets." + key + ".location.x");
                    double y = config.getDouble("carpets." + key + ".location.y");
                    double z = config.getDouble("carpets." + key + ".location.z");
                    float yaw = (float) config.getDouble("carpets." + key + ".location.yaw");
                    float pitch = (float) config.getDouble("carpets." + key + ".location.pitch");
                    Location loc = new Location(Bukkit.getWorld(worldName), x, y, z, yaw, pitch);

                    Material material = Material.valueOf(config.getString("carpets." + key + ".material"));
                    int customModelData = config.getInt("carpets." + key + ".customModelData", 0);
                    String glowColor = config.getString("carpets." + key + ".glowColor");
                    
                    Particle particle = Particle.END_ROD;
                    String partStr = config.getString("carpets." + key + ".particle");
                    if (partStr != null) {
                        particle = Particle.valueOf(partStr);
                    }

                    int motorLevel = config.getInt("carpets." + key + ".motorLevel", 1);

                    // Clean up any old entities saved in world to prevent duplicates
                    String displayUuidStr = config.getString("carpets." + key + ".entities.display");
                    String holoUuidStr = config.getString("carpets." + key + ".entities.hologram");
                    if (loc.getWorld() != null) {
                        try {
                            if (displayUuidStr != null) {
                                UUID displayUuid = UUID.fromString(displayUuidStr);
                                for (Entity e : loc.getWorld().getNearbyEntities(loc, 3.0, 3.0, 3.0)) {
                                    if (e.getUniqueId().equals(displayUuid)) {
                                        e.remove();
                                        break;
                                    }
                                }
                            }
                            if (holoUuidStr != null) {
                                UUID holoUuid = UUID.fromString(holoUuidStr);
                                for (Entity e : loc.getWorld().getNearbyEntities(loc, 3.0, 3.0, 3.0)) {
                                    if (e.getUniqueId().equals(holoUuid)) {
                                        e.remove();
                                        break;
                                    }
                                }
                            }
                        } catch (Exception ignored) {}
                    }

                    ParkedCarpet pc = new ParkedCarpet(id, ownerUuid, ownerName, loc, material, customModelData, glowColor, particle, motorLevel);
                    parkedCarpets.put(id, pc);

                    // Spawn if world is loaded
                    if (loc.getWorld() != null) {
                        pc.spawn();
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Error loading parked carpet " + key + ": " + e.getMessage());
                }
            }
        }
        saveConfigAsync();
    }

    public void saveParkedCarpets() {
        if (config == null) return;
        config.set("carpets", null); // Reset

        for (ParkedCarpet pc : parkedCarpets.values()) {
            String key = pc.getId().toString();
            config.set("carpets." + key + ".ownerUuid", pc.getOwnerUuid().toString());
            config.set("carpets." + key + ".ownerName", pc.getOwnerName());
            org.bukkit.World world = pc.getLocation().getWorld();
            if (world == null) continue;
            config.set("carpets." + key + ".location.world", world.getName());
            config.set("carpets." + key + ".location.x", pc.getLocation().getX());
            config.set("carpets." + key + ".location.y", pc.getLocation().getY());
            config.set("carpets." + key + ".location.z", pc.getLocation().getZ());
            config.set("carpets." + key + ".location.yaw", pc.getLocation().getYaw());
            config.set("carpets." + key + ".location.pitch", pc.getLocation().getPitch());
            config.set("carpets." + key + ".material", pc.getMaterial().name());
            config.set("carpets." + key + ".customModelData", pc.getCustomModelData());
            config.set("carpets." + key + ".glowColor", pc.getGlowColor());
            config.set("carpets." + key + ".particle", pc.getParticle().name());
            config.set("carpets." + key + ".motorLevel", pc.getMotorLevel());

            if (pc.getDisplayEntity() != null) {
                config.set("carpets." + key + ".entities.display", pc.getDisplayEntity().getUniqueId().toString());
            }
            if (pc.getHologramEntity() != null) {
                config.set("carpets." + key + ".entities.hologram", pc.getHologramEntity().getUniqueId().toString());
            }
        }
        saveConfigAsync();
    }

    private static final Object SAVE_LOCK = new Object();

    private void saveConfigAsync() {
        if (config == null) return;
        String yamlData = config.saveToString();
        File targetFile = dataFile;
        Runnable saveTask = () -> {
            synchronized (SAVE_LOCK) {
                try (java.io.OutputStreamWriter writer = new java.io.OutputStreamWriter(new java.io.FileOutputStream(targetFile), java.nio.charset.StandardCharsets.UTF_8)) {
                    writer.write(yamlData);
                } catch (IOException e) {
                    plugin.getLogger().warning("Could not save parked_carpets.yml: " + e.getMessage());
                }
            }
        };

        if (fr.skynex.magiccarpet.util.FoliaScheduler.isFolia()) {
            Bukkit.getAsyncScheduler().runNow(plugin, task -> saveTask.run());
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, saveTask);
        }
    }

    public ParkedCarpet getParkedCarpetNear(Location loc, double radius) {
        ParkedCarpet nearest = null;
        double nearDistSq = radius * radius;

        for (ParkedCarpet pc : parkedCarpets.values()) {
            if (pc.getLocation().getWorld() != null && loc.getWorld() != null && pc.getLocation().getWorld().equals(loc.getWorld())) {
                double distSq = pc.getLocation().distanceSquared(loc);
                if (distSq <= nearDistSq) {
                    nearest = pc;
                    nearDistSq = distSq;
                }
            }
        }
        return nearest;
    }

    public List<ParkedCarpet> getParkedCarpetsByOwner(UUID ownerUuid) {
        List<ParkedCarpet> list = new ArrayList<>();
        for (ParkedCarpet pc : parkedCarpets.values()) {
            if (pc.getOwnerUuid().equals(ownerUuid)) {
                list.add(pc);
            }
        }
        return list;
    }

    public boolean parkCarpet(Player player) {
        CarpetSession session = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (session == null) {
            return false;
        }

        // Get active features of the flying carpet
        Material material = plugin.getCarpetManager().getPlayerPreferredMaterial(player.getUniqueId());
        if (material == null) {
            fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
            String matName = config != null ? config.defaultMaterial : "CYAN_STAINED_GLASS";
            material = Material.getMaterial(matName);
            if (material == null) material = Material.CYAN_STAINED_GLASS;
        }

        Integer cmd = player.getPersistentDataContainer().get(MagicCarpet.KEY_CUSTOM_MODEL_DATA, PersistentDataType.INTEGER);
        int customModelVal = (cmd != null) ? cmd : 0;

        String glowColor = player.getPersistentDataContainer().get(MagicCarpet.KEY_GLOW_COLOR, PersistentDataType.STRING);
        
        Particle particle = Particle.END_ROD;
        String partStr = player.getPersistentDataContainer().get(MagicCarpet.KEY_PARTICLE, PersistentDataType.STRING);
        if (partStr != null) {
            try { particle = Particle.valueOf(partStr); } catch (Exception ignored) {}
        }

        int motorLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL, PersistentDataType.INTEGER, 1);

        // Capture exactly where the player stands
        Location loc = player.getLocation();
        fr.skynex.magiccarpet.api.events.CarpetParkEvent parkEvent = new fr.skynex.magiccarpet.api.events.CarpetParkEvent(player, loc);
        Bukkit.getPluginManager().callEvent(parkEvent);
        if (parkEvent.isCancelled()) {
            return false;
        }
        
        // Remove flying carpet
        plugin.getCarpetManager().removeCarpet(player);

        // Instantiate and spawn the parked carpet
        UUID id = UUID.randomUUID();
        ParkedCarpet pc = new ParkedCarpet(id, player.getUniqueId(), player.getName(), loc, material, customModelVal, glowColor, particle, motorLvl);
        pc.spawn();
        
        parkedCarpets.put(id, pc);
        saveParkedCarpets();
        return true;
    }

    public boolean unparkCarpet(Player player, ParkedCarpet pc) {
        if (!pc.getOwnerUuid().equals(player.getUniqueId()) && !player.hasPermission("magiccarpet.admin")) {
            return false;
        }
        fr.skynex.magiccarpet.api.events.CarpetUnparkEvent unparkEvent = new fr.skynex.magiccarpet.api.events.CarpetUnparkEvent(player, pc.getLocation());
        Bukkit.getPluginManager().callEvent(unparkEvent);
        if (unparkEvent.isCancelled()) {
            return false;
        }

        pc.despawn();
        parkedCarpets.remove(pc.getId());
        saveParkedCarpets();

        // Turn back into flying carpet instantly
        plugin.getCarpetManager().createCarpet(player);
        return true;
    }

    public int getParkedCarpetCount(UUID owner) {
        if (owner == null) return 0;
        int count = 0;
        for (ParkedCarpet pc : parkedCarpets.values()) {
            if (owner.equals(pc.getOwnerUuid())) count++;
        }
        return count;
    }

    public int unparkAll(UUID owner) {
        if (owner == null) return 0;
        int count = 0;
        java.util.Iterator<Map.Entry<UUID, ParkedCarpet>> it = parkedCarpets.entrySet().iterator();
        while (it.hasNext()) {
            ParkedCarpet pc = it.next().getValue();
            if (owner.equals(pc.getOwnerUuid())) {
                pc.despawn();
                it.remove();
                count++;
            }
        }
        if (count > 0) saveParkedCarpets();
        return count;
    }

    public void cleanup() {
        saveParkedCarpets();
        for (ParkedCarpet pc : parkedCarpets.values()) {
            pc.despawn();
        }
    }
}
