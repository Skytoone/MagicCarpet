package fr.skynex.magiccarpet.carpet;

import fr.skynex.magiccarpet.MagicCarpet;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import org.bukkit.persistence.PersistentDataType;

import fr.skynex.magiccarpet.util.BlockKey;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CarpetManager {

    private final Map<UUID, CarpetSession> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, Material> preferredMaterials = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastCombatTimes = new ConcurrentHashMap<>();
    private final Map<UUID, Long> summonCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> pendingInvites = new ConcurrentHashMap<>();
    private final Map<UUID, fr.skynex.magiccarpet.util.FoliaScheduler.RepeatingTask> activeTasks = new ConcurrentHashMap<>();

    public CarpetManager(MagicCarpet plugin) {
        // No global timer task; tasks are scheduled per-player on creation
    }

    public void tagCombat(UUID uuid) {
        lastCombatTimes.put(uuid, System.currentTimeMillis());
    }

    public boolean isInCombat(UUID uuid) {
        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
        if (config == null || !config.enableCombatTag) {
            return false;
        }
        Player p = Bukkit.getPlayer(uuid);
        if (p != null && fr.skynex.magiccarpet.hook.CombatIntegrationManager.isInExternalCombat(p)) {
            return true;
        }
        Long lastTime = lastCombatTimes.get(uuid);
        if (lastTime == null) {
            return false;
        }
        int durationSeconds = config.combatDuration;
        return (System.currentTimeMillis() - lastTime) < (durationSeconds * 1000L);
    }

    public boolean isWorldAllowed(String worldName) {
        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
        if (config == null)
            return true;
        List<String> disabledWorlds = config.disabledWorlds;
        return !disabledWorlds.contains(worldName);
    }

    public CarpetSession getSession(UUID uuid) {
        return sessions.get(uuid);
    }

    public java.util.Set<UUID> getActivePilots() {
        return java.util.Collections.unmodifiableSet(new java.util.HashSet<>(sessions.keySet()));
    }

    public Map<UUID, Material> getPreferredMaterials() {
        return preferredMaterials;
    }

    public void setPlayerPreferredMaterial(UUID uuid, Material mat) {
        preferredMaterials.put(uuid, mat);
    }

    public Material getPlayerPreferredMaterial(UUID uuid) {
        Material mem = preferredMaterials.get(uuid);
        if (mem != null)
            return mem;

        // Fallback to persistent data container if not in memory
        Player p = Bukkit.getPlayer(uuid);
        if (p != null && p.isOnline()) {
            String matStr = p.getPersistentDataContainer().get(MagicCarpet.KEY_MATERIAL, PersistentDataType.STRING);
            if (matStr != null) {
                try {
                    Material diskMat = Material.valueOf(matStr);
                    preferredMaterials.put(uuid, diskMat);
                    return diskMat;
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    public void toggleCarpet(Player player) {
        FileConfiguration msgConfig = MagicCarpet.getInstance().getMessagesConfig();
        String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");

        if (sessions.containsKey(player.getUniqueId())) {
            removeCarpet(player);
            String raw = msgConfig.getString("deactivated", "&cYour magic carpet has disappeared!");
            player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
        } else {
            // Cooldown validation
            fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
            int cooldownSec = config != null ? config.cooldownsSummonCooldown : 3;
            if (cooldownSec > 0 && summonCooldowns.containsKey(player.getUniqueId())) {
                long expiry = summonCooldowns.get(player.getUniqueId());
                long remainingMs = expiry - System.currentTimeMillis();
                if (remainingMs > 0) {
                    double remainingSec = Math.ceil(remainingMs / 1000.0);
                    String raw = msgConfig.getString("summon-cooldown",
                            "&cPlease wait <seconds>s before summoning your carpet again.");
                    raw = raw.replace("<seconds>", String.valueOf((int) remainingSec));
                    player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
                    return;
                }
            }

            // World validation
            if (!isWorldAllowed(player.getWorld().getName())) {
                String raw = msgConfig.getString("world-disabled", "&cThe magic carpet is disabled in this world!");
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
                return;
            }

            // Combat tag validation
            if (isInCombat(player.getUniqueId())) {
                String raw = msgConfig.getString("in-combat", "&cYou cannot summon your carpet while in combat!");
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
                return;
            }

            // Fuel validation
            if (config != null && config.energyEnabled) {
                Double stored = player.getPersistentDataContainer().get(MagicCarpet.KEY_ENERGY,
                        PersistentDataType.DOUBLE);
                if (stored != null && stored <= 0.0) {
                    String raw = msgConfig.getString("no-energy-spawn",
                            "&c⚡ You have no energy left to summon your carpet! Right-click with fuel to recharge.");
                    player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
                    return;
                }
            }

            // Claims & WorldGuard Validation
            if (!fr.skynex.magiccarpet.hook.ClaimManager.isFlightAllowed(player, player.getLocation())) {
                String raw = msgConfig.getString("worldguard-blocked", "&c⚡ Flight is restricted in this region!");
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
                return;
            }
            if (MagicCarpet.getInstance().isWorldGuardEnabled()) {
                if (!fr.skynex.magiccarpet.hook.WorldGuardHook.isFlightAllowed(player, player.getLocation())) {
                    String raw = msgConfig.getString("worldguard-blocked", "&c⚡ Flight is restricted in this region!");
                    player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
                    return;
                }
            }

            // Apply Summon Cooldown
            int summonCooldownVal = config != null ? config.cooldownsSummonCooldown : 3;
            if (summonCooldownVal > 0) {
                summonCooldowns.put(player.getUniqueId(), System.currentTimeMillis() + (summonCooldownVal * 1000L));
            }

            createCarpet(player);
            String raw = msgConfig.getString("activated", "&bSummoning magic carpet...");
            player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + raw));
        }
    }

    public void cleanupPlayerData(UUID uuid) {
        lastCombatTimes.remove(uuid);
        summonCooldowns.remove(uuid);
        pendingInvites.remove(uuid);
        pendingInvites.values().removeIf(target -> target.equals(uuid));
        preferredMaterials.remove(uuid);
    }

    public void createCarpet(Player player) {
        fr.skynex.magiccarpet.api.events.CarpetSummonEvent summonEvent = new fr.skynex.magiccarpet.api.events.CarpetSummonEvent(player);
        Bukkit.getPluginManager().callEvent(summonEvent);
        if (summonEvent.isCancelled()) {
            return;
        }
        if (hasCarpet(player.getUniqueId())) {
            removeCarpet(player);
        }

        CarpetSession session = new CarpetSession(player);
        if (!session.isActive()) {
            player.getPersistentDataContainer().remove(MagicCarpet.KEY_ACTIVE);
            return;
        }

        // Persistence: Mark as active
        player.getPersistentDataContainer().set(MagicCarpet.KEY_ACTIVE, PersistentDataType.BYTE, (byte) 1);
        UUID uuid = player.getUniqueId();
        sessions.put(uuid, session);

        fr.skynex.magiccarpet.util.FoliaScheduler.RepeatingTask task = fr.skynex.magiccarpet.util.FoliaScheduler
                .runTimer(
                        MagicCarpet.getInstance(),
                        player,
                        () -> {
                            if (!session.isActive() || !player.isOnline()) {
                                removeCarpet(player);
                            } else {
                                session.update();
                                if (!session.isActive()) {
                                    removeCarpet(player);
                                }
                            }
                        },
                        1L,
                        1L);
        if (sessions.containsKey(uuid)) {
            activeTasks.put(uuid, task);
        } else {
            task.cancel();
        }
    }

    public void removeCarpet(Player player) {
        Bukkit.getPluginManager().callEvent(new fr.skynex.magiccarpet.api.events.CarpetDismissEvent(player));
        // Persistence: Mark as inactive
        player.getPersistentDataContainer().remove(MagicCarpet.KEY_ACTIVE);

        CarpetSession session = sessions.remove(player.getUniqueId());
        if (session != null) {
            session.remove();

            if (MagicCarpet.getInstance().getPlayerListener() != null) {
                MagicCarpet.getInstance().getPlayerListener().addFallProtection(player.getUniqueId());
            }
        }

        fr.skynex.magiccarpet.util.FoliaScheduler.RepeatingTask task = activeTasks.remove(player.getUniqueId());
        if (task != null) {
            task.cancel();
        }
    }

    public boolean hasCarpet(UUID uuid) {
        return sessions.containsKey(uuid);
    }

    private static final Map<BlockKey, Integer> CARPET_BARRIERS = new ConcurrentHashMap<>();
    private static final Map<BlockKey, org.bukkit.block.data.BlockData> ORIGINAL_BLOCK_DATA = new ConcurrentHashMap<>();

    public static void claimCarpetBlock(org.bukkit.block.Block b,
            Map<org.bukkit.block.Block, org.bukkit.block.data.BlockData> sessionOverridden) {
        if (sessionOverridden.containsKey(b))
            return;

        BlockKey key = BlockKey.fromBlock(b);
        org.bukkit.Material type = b.getType();
        if (type == org.bukkit.Material.AIR || type == org.bukkit.Material.CAVE_AIR
                || type == org.bukkit.Material.VOID_AIR || CARPET_BARRIERS.containsKey(key)) {
            CARPET_BARRIERS.compute(key, (k, count) -> {
                if (count == null) {
                    ORIGINAL_BLOCK_DATA.put(k, b.getBlockData());
                    b.setType(org.bukkit.Material.BARRIER, false);
                    return 1;
                } else {
                    return count + 1;
                }
            });
            sessionOverridden.put(b, ORIGINAL_BLOCK_DATA.get(key));
        }
    }

    public static void releaseCarpetBlock(org.bukkit.block.Block b,
            Map<org.bukkit.block.Block, org.bukkit.block.data.BlockData> sessionOverridden) {
        sessionOverridden.remove(b);
        BlockKey key = BlockKey.fromBlock(b);
        CARPET_BARRIERS.computeIfPresent(key, (k, count) -> {
            if (count <= 1) {
                org.bukkit.block.data.BlockData original = ORIGINAL_BLOCK_DATA.remove(k);
                if (original != null) {
                    b.setBlockData(original, false);
                } else {
                    b.setType(org.bukkit.Material.AIR, false);
                }
                return null; // Removes key from map
            } else {
                return count - 1;
            }
        });
    }

    public void cleanup() {
        for (CarpetSession session : sessions.values()) {
            session.remove();
        }
        sessions.clear();
        for (fr.skynex.magiccarpet.util.FoliaScheduler.RepeatingTask task : activeTasks.values()) {
            task.cancel();
        }
        activeTasks.clear();
        CARPET_BARRIERS.forEach((key, count) -> {
            org.bukkit.World w = Bukkit.getWorld(key.getWorldName());
            if (w != null) {
                Runnable resetBlock = () -> {
                    org.bukkit.block.Block block = w.getBlockAt(key.getX(), key.getY(), key.getZ());
                    org.bukkit.block.data.BlockData original = ORIGINAL_BLOCK_DATA.get(key);
                    if (original != null) {
                        block.setBlockData(original, false);
                    } else {
                        block.setType(org.bukkit.Material.AIR, false);
                    }
                };
                if (fr.skynex.magiccarpet.util.FoliaScheduler.isFolia()) {
                    Bukkit.getRegionScheduler().run(MagicCarpet.getInstance(), w, key.getX() >> 4, key.getZ() >> 4, task -> resetBlock.run());
                } else {
                    resetBlock.run();
                }
            }
        });
        CARPET_BARRIERS.clear();
        ORIGINAL_BLOCK_DATA.clear();
    }

    public Map<UUID, UUID> getPendingInvites() {
        return pendingInvites;
    }

    public java.util.Collection<CarpetSession> getSessionsValues() {
        return sessions.values();
    }
}
