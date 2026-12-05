package fr.skynex.magiccarpet.listener;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.util.ColorUtils;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerListener implements Listener {

    private final MagicCarpet plugin;
    private final Set<UUID> fallProtectionUsers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> lastSneakTimes = new ConcurrentHashMap<>();

    public PlayerListener(MagicCarpet plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Check if the carpet was active before disconnect/reboot
        if (player.getPersistentDataContainer().has(MagicCarpet.KEY_ACTIVE, PersistentDataType.BYTE)) {
            // Small delay for world to load
            fr.skynex.magiccarpet.util.FoliaScheduler.runLater(plugin, player, () -> {
                if (player.isOnline()) {
                    plugin.getCarpetManager().createCarpet(player);
                }
            }, 5L);
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();

        // Verify active carpet AND check if new world is restricted
        if (plugin.getCarpetManager().hasCarpet(player.getUniqueId())) {
            if (!plugin.getCarpetManager().isWorldAllowed(player.getWorld().getName())) {

                // Force deactivation
                plugin.getCarpetManager().removeCarpet(player);

                // Send notification
                FileConfiguration msgConfig = plugin.getMessagesConfig();
                String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                String raw = msgConfig.getString("world-disabled", "&cLe tapis magique est interdit dans ce monde !");
                player.sendMessage(ColorUtils.parse(prefix + raw));
            }
        }
    }

    @EventHandler
    public void onDismount(org.bukkit.event.entity.EntityDismountEvent event) {
        if (event.getEntity() instanceof Player player) {
            UUID uuid = player.getUniqueId();
            for (fr.skynex.magiccarpet.carpet.CarpetSession session : plugin.getCarpetManager().getSessionsValues()) {
                if (session.getPassengerUUIDs().contains(uuid)) {
                    session.removePassenger(uuid);
                    break;
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // Remove from passenger sessions
        for (fr.skynex.magiccarpet.carpet.CarpetSession session : plugin.getCarpetManager().getSessionsValues()) {
            if (session.getPassengerUUIDs().contains(uuid)) {
                session.removePassenger(uuid);
                break;
            }
        }

        if (plugin.getCarpetManager().hasCarpet(player.getUniqueId())) {
            fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
            if (config == null || config.limitsSafeLogoutTeleport) {
                Location loc = player.getLocation().clone();
                int minY = player.getWorld().getMinHeight();

                // Trace downwards until solid ground discovered (ignoring carpet BARRIER blocks)
                while (loc.getY() > minY) {
                    org.bukkit.Material type = loc.getBlock().getType();
                    if (type.isSolid() && type != org.bukkit.Material.BARRIER) {
                        break;
                    }
                    loc.subtract(0, 1, 0);
                }

                if (loc.getY() > minY) {
                    loc.add(0, 1.05, 0); // Top of safe block
                    player.teleport(loc);
                }
            }
            plugin.getCarpetManager().removeCarpet(player);
        }
        lastSneakTimes.remove(uuid);
        plugin.getCarpetManager().cleanupPlayerData(uuid);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getCarpetManager().removeCarpet(event.getEntity());
    }

    @EventHandler
    public void onPvpDamage(EntityDamageByEntityEvent event) {
        // Exit if combat system is not active
        fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
        if (config == null || !config.enableCombatTag)
            return;
        if (event.isCancelled())
            return;

        if (!(event.getEntity() instanceof Player victim))
            return;

        // Resolve attacker entity
        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof org.bukkit.entity.Tameable tameable && tameable.getOwner() instanceof Player p) {
            attacker = p;
        }

        // Check for authentic PvP interaction
        if (attacker != null && !attacker.equals(victim)) {
            // 1. Apply tag to BOTH participants (Victim & Attacker)
            plugin.getCarpetManager().tagCombat(victim.getUniqueId());
            plugin.getCarpetManager().tagCombat(attacker.getUniqueId());

            // 2. Dissolve victim's vehicle immediately!
            if (plugin.getCarpetManager().hasCarpet(victim.getUniqueId())) {
                plugin.getCarpetManager().removeCarpet(victim);

                // Warning
                FileConfiguration msgConfig = plugin.getMessagesConfig();
                String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                String raw = msgConfig.getString("hit-off-carpet", "&c💥 You were hit! Your carpet dissolved!");
                victim.sendMessage(ColorUtils.parse(prefix + raw));
            }

            // Optional: Also drop attacker carpet to prevent unfair aerial abuse
            if (plugin.getCarpetManager().hasCarpet(attacker.getUniqueId())) {
                plugin.getCarpetManager().removeCarpet(attacker);

                FileConfiguration msgConfig = plugin.getMessagesConfig();
                String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                String raw = msgConfig.getString("hit-off-carpet", "&c💥 You entered combat! Your carpet dissolved!");
                attacker.sendMessage(ColorUtils.parse(prefix + raw));
            }
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player))
            return;

        // Negate fall damage if active or just disabled
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            if (plugin.getCarpetManager().hasCarpet(player.getUniqueId())
                    || fallProtectionUsers.contains(player.getUniqueId())) {

                fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
                if (config == null || config.allowFallDamagePrevent) {
                    event.setCancelled(true);
                    fallProtectionUsers.remove(player.getUniqueId()); // Revoke safety after capture
                }
            }
        }
    }

    public void addFallProtection(UUID uuid) {
        fallProtectionUsers.add(uuid);
        // Safe cleanup enforced after max 10 seconds timeout
        Player player = org.bukkit.Bukkit.getPlayer(uuid);
        fr.skynex.magiccarpet.util.FoliaScheduler.runLater(plugin, player, () -> fallProtectionUsers.remove(uuid),
                200L);
    }

    @EventHandler
    public void onInteract(org.bukkit.event.player.PlayerInteractEvent event) {
        fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
        if (config == null || !config.energyEnabled)
            return;

        // Track right-click inputs
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR &&
                event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        org.bukkit.inventory.ItemStack item = event.getItem();
        if (item == null || item.getType() == org.bukkit.Material.AIR)
            return;

        Player player = event.getPlayer();
        double chargeAmount = config.chargeItems.getOrDefault(item.getType(), 0.0);
        if (chargeAmount <= 0.0
                && fr.skynex.magiccarpet.api.MagicCarpetProvider.isReady()
                && fr.skynex.magiccarpet.api.MagicCarpetProvider.get() instanceof fr.skynex.magiccarpet.api.impl.MagicCarpetAPIImpl api) {
            for (fr.skynex.magiccarpet.api.hook.CarpetFuelProvider provider : api.getFuelProviders()) {
                try {
                    double val = provider.getEnergyValue(player, item);
                    if (val > 0.0) {
                        chargeAmount = val;
                        break;
                    }
                } catch (Throwable ignored) {}
            }
        }
        if (chargeAmount <= 0.0)
            return;

        event.setCancelled(true);
        double maxEnergy = config.maxEnergy;

        double current = maxEnergy;
        fr.skynex.magiccarpet.carpet.CarpetSession session = plugin.getCarpetManager().getSession(player.getUniqueId());
        if (session != null) {
            current = session.getCurrentEnergy();
        } else {
            Double stored = player.getPersistentDataContainer().get(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE);
            if (stored != null) {
                current = stored;
            }
        }

        // Cap ceiling sentinel
        if (current >= maxEnergy) {
            FileConfiguration msgConfig = plugin.getMessagesConfig();
            String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
            String msg = msgConfig.getString("energy-full", "&a⚡ Your carpet energy is already full!");
            player.sendMessage(ColorUtils.parse(prefix + msg));
            return;
        }

        // Atomically reduce material inventory payload
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItem(event.getHand(), null);
        }

        // Commit injection delta
        if (session != null) {
            session.addEnergy(chargeAmount);
        } else {
            double next = Math.min(maxEnergy, current + chargeAmount);
            player.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, next);
        }

        // Dispatch localized soundscape and atmospheric particles
        String soundStr = config.energySoundCharge;
        org.bukkit.Sound parsedSound = plugin.parseSound(soundStr);
        if (parsedSound != null) {
            player.playSound(player.getLocation(), parsedSound, 1.0f, 1.2f);
        }

        player.spawnParticle(org.bukkit.Particle.FIREWORK, player.getLocation().add(0, 1, 0), 15, 0.3, 0.3, 0.3, 0.05);

        FileConfiguration msgConfig = plugin.getMessagesConfig();
        String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
        String msg = msgConfig.getString("energy-charged", "&a⚡ Refueled! +<amount> energy.")
                .replace("<amount>", String.valueOf((int) chargeAmount));
        player.sendMessage(ColorUtils.parse(prefix + msg));
    }

    @EventHandler
    public void onInteractEntity(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking())
            return;

        org.bukkit.entity.Entity entity = event.getRightClicked();
        if (entity instanceof org.bukkit.entity.Display || entity instanceof org.bukkit.entity.TextDisplay) {
            fr.skynex.magiccarpet.carpet.ParkedCarpet pc = null;
            for (fr.skynex.magiccarpet.carpet.ParkedCarpet parked : plugin.getParkedCarpetManager()
                    .getParkedCarpetsByOwner(player.getUniqueId())) {
                if ((parked.getDisplayEntity() != null
                        && parked.getDisplayEntity().getUniqueId().equals(entity.getUniqueId())) ||
                        (parked.getHologramEntity() != null
                                && parked.getHologramEntity().getUniqueId().equals(entity.getUniqueId()))) {
                    pc = parked;
                    break;
                }
            }
            if (pc != null) {
                event.setCancelled(true);
                plugin.getParkedCarpetManager().unparkCarpet(player, pc);
                FileConfiguration msgConfig = plugin.getMessagesConfig();
                String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                player.sendMessage(ColorUtils.parse(prefix + "&a✅ Vous avez récupéré votre tapis magique !"));
                player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.0f);
            }
        }
    }

    @EventHandler
    public void onInteractBlock(org.bukkit.event.player.PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK)
            return;
        Player player = event.getPlayer();
        if (!player.isSneaking())
            return;

        Location clickLoc = event.getClickedBlock().getLocation();
        fr.skynex.magiccarpet.carpet.ParkedCarpet pc = plugin.getParkedCarpetManager().getParkedCarpetNear(clickLoc,
                1.8);
        if (pc != null && pc.getOwnerUuid().equals(player.getUniqueId())) {
            event.setCancelled(true);
            plugin.getParkedCarpetManager().unparkCarpet(player, pc);
            FileConfiguration msgConfig = plugin.getMessagesConfig();
            String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
            player.sendMessage(ColorUtils.parse(prefix + "&a✅ Vous avez récupéré votre tapis magique !"));
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.0f);
        }
    }

    @EventHandler
    public void onToggleSneak(org.bukkit.event.player.PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // 1. If passenger sneaks, dismount them cleanly from carpet
        if (event.isSneaking()) {
            for (fr.skynex.magiccarpet.carpet.CarpetSession session : plugin.getCarpetManager().getSessionsValues()) {
                if (session.getPassengerUUIDs().contains(uuid)) {
                    session.removePassenger(uuid);
                    FileConfiguration msgConfig = plugin.getMessagesConfig();
                    String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                    player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("passenger-left", "&7You left the carpet.")));
                    return;
                }
            }
        }

        // 2. Double sneak detection for Barrel Roll
        if (event.isSneaking()) {
            fr.skynex.magiccarpet.carpet.CarpetSession session = plugin.getCarpetManager().getSession(uuid);
            if (session != null) {
                long now = System.currentTimeMillis();
                long lastSneak = lastSneakTimes.getOrDefault(uuid, 0L);
                if (now - lastSneak < 300L) {
                    if (session.triggerRoll()) {
                        // Success!
                    } else {
                        FileConfiguration msgConfig = plugin.getMessagesConfig();
                        String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                        player.sendMessage(ColorUtils.parse(prefix
                                + msgConfig.getString("roll-cooldown", "&cWait before doing another barrel roll!")));
                    }
                }
                lastSneakTimes.put(uuid, now);
            }
        }
    }
}
