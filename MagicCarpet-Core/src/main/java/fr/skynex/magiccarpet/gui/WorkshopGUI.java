package fr.skynex.magiccarpet.gui;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.carpet.CarpetSession;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class WorkshopGUI implements Listener {

    private final MagicCarpet plugin;
    private final String title = "&d&lCarpet Workshop &8» &fForge";
    private final int size = 36;

    // Costs configuration
    private final int[] motorCosts = {0, 1000, 5000, 10000, 25000};
    private final int[] batteryCosts = {0, 1000, 5000, 10000, 25000};
    private final int[] exhaustCosts = {0, 2000, 7500, 15000, 35000};
    private final int[] bagCosts = {2500, 7500, 15000};
    private final int[] lightCosts = {3000};
    private final int[] magnetCosts = {4000, 12000};
    private final int[] solarCosts = {5000, 15000};

    public WorkshopGUI(MagicCarpet plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Component titleComp = LegacyComponentSerializer.legacyAmpersand().deserialize(title);
        Inventory inv = Bukkit.createInventory(new WorkshopGUIHolder(), size, titleComp);

        // Fill background with elegant glass panel styling
        ItemStack bg = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta bgMeta = bg.getItemMeta();
        if (bgMeta != null) {
            bgMeta.displayName(Component.empty());
            bg.setItemMeta(bgMeta);
        }

        ItemStack border = new ItemStack(Material.PINK_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }

        for (int i = 0; i < size; i++) {
            if (i < 9 || i >= 27 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, border);
            } else {
                inv.setItem(i, bg);
            }
        }

        // Fetch Player PDC upgrade values
        int motorLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL, PersistentDataType.INTEGER, 1);
        int batteryLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BATTERY_LEVEL, PersistentDataType.INTEGER, 1);
        int exhaustLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_EXHAUST_LEVEL, PersistentDataType.INTEGER, 1);
        int cabinLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_CABIN_LEVEL, PersistentDataType.INTEGER, 1);
        int bagLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BAG_LEVEL, PersistentDataType.INTEGER, 0);
        int lightLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_LIGHT_LEVEL, PersistentDataType.INTEGER, 0);
        int magnetLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MAGNET_LEVEL, PersistentDataType.INTEGER, 0);
        int solarLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_SOLAR_LEVEL, PersistentDataType.INTEGER, 0);

        // Row 1 Upgrades
        inv.setItem(10, createMotorItem(motorLvl));
        inv.setItem(12, createBatteryItem(batteryLvl));
        inv.setItem(14, createExhaustItem(exhaustLvl));
        inv.setItem(16, createCabinItem(cabinLvl));

        // Row 2 Utility Upgrades
        inv.setItem(19, createBagItem(bagLvl));
        inv.setItem(21, createLightItem(lightLvl));
        inv.setItem(23, createMagnetItem(magnetLvl));
        inv.setItem(25, createSolarItem(solarLvl));

        // Close Button (Slot 31)
        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = close.getItemMeta();
        if (closeMeta != null) {
            closeMeta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&c&lFermer l'Atelier")
                    .decoration(TextDecoration.ITALIC, false));
            close.setItemMeta(closeMeta);
        }
        inv.setItem(31, close);

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.6f, 1.2f);
    }

    private String formatMoney(double amount) {
        if (plugin.getEconomy() != null) {
            return plugin.getEconomy().format(amount);
        }
        return (int) amount + "$";
    }

    private ItemStack createMotorItem(int lvl) {
        ItemStack item = new ItemStack(Material.FEATHER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&b&lMoteur (Vitesse) &7- Lvl " + lvl)
                    .decoration(TextDecoration.ITALIC, false));

            float baseSpeed = plugin.getCarpetConfig() != null ? plugin.getCarpetConfig().walkSpeed : 0.35f;
            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Propulse votre tapis à des vitesses folles.").decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eStatistiques actuelles :").decoration(TextDecoration.ITALIC, false));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Vitesse: &b" + (baseSpeed + (lvl - 1) * 0.05f)).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());

            if (lvl >= 5) {
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lAMÉLIORATION MAXIMALE").decoration(TextDecoration.ITALIC, false));
            } else {
                int cost = motorCosts[lvl];
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eProchain niveau (Lvl " + (lvl + 1) + ") :").decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Vitesse: &b" + (baseSpeed + lvl * 0.05f) + " &a(+0.05)").decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Coût: &6" + formatMoney(cost)).decoration(TextDecoration.ITALIC, false));
                lore.add(Component.empty());
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&d▶ Clic pour améliorer !").decoration(TextDecoration.ITALIC, false));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createBatteryItem(int lvl) {
        ItemStack item = new ItemStack(Material.REDSTONE_TORCH);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&e&lBatterie (Énergie) &7- Lvl " + lvl)
                    .decoration(TextDecoration.ITALIC, false));

            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Optimise le flux d'énergie de votre tapis.").decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eStatistiques actuelles :").decoration(TextDecoration.ITALIC, false));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Consommation: &b-" + ((lvl - 1) * 15) + "%").decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());

            if (lvl >= 5) {
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lAMÉLIORATION MAXIMALE").decoration(TextDecoration.ITALIC, false));
            } else {
                int cost = batteryCosts[lvl];
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eProchain niveau (Lvl " + (lvl + 1) + ") :").decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Consommation: &b-" + (lvl * 15) + "% &a(-15%)").decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Coût: &6" + formatMoney(cost)).decoration(TextDecoration.ITALIC, false));
                lore.add(Component.empty());
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&d▶ Clic pour améliorer !").decoration(TextDecoration.ITALIC, false));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createExhaustItem(int lvl) {
        ItemStack item = new ItemStack(Material.BLAZE_POWDER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&d&lÉchappement (Particules) &7- Lvl " + lvl)
                    .decoration(TextDecoration.ITALIC, false));

            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Libère des traînées de particules flamboyantes.").decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eStatistiques actuelles :").decoration(TextDecoration.ITALIC, false));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Sillages débloqués: &b" + getExhaustBenefits(lvl)).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());

            if (lvl >= 5) {
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lAMÉLIORATION MAXIMALE").decoration(TextDecoration.ITALIC, false));
            } else {
                int cost = exhaustCosts[lvl];
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eProchain niveau (Lvl " + (lvl + 1) + ") :").decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Débloque: &b" + getExhaustBenefits(lvl + 1)).decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Coût: &6" + formatMoney(cost)).decoration(TextDecoration.ITALIC, false));
                lore.add(Component.empty());
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&d▶ Clic pour améliorer !").decoration(TextDecoration.ITALIC, false));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private String getExhaustBenefits(int lvl) {
        return switch (lvl) {
            case 1 -> "End Rod (Par défaut)";
            case 2 -> "Flammes éternelles (Flame)";
            case 3 -> "Âmes Tourmentées (Soul)";
            case 4 -> "Souffle de Dragon (Dragon Breath)";
            case 5 -> "Énergie Céleste (Totem / Cherry)";
            default -> "Inconnu";
        };
    }

    private ItemStack createCabinItem(int lvl) {
        ItemStack item = new ItemStack(Material.OAK_BOAT);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lHabitacle (Sièges) &7- Lvl " + lvl)
                    .decoration(TextDecoration.ITALIC, false));

            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Permet d'accueillir des passagers sur le tapis.").decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eStatistiques actuelles :").decoration(TextDecoration.ITALIC, false));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Capacité: &b" + lvl + " place(s) " + (lvl == 1 ? "(Pilote uniquement)" : "(Pilote + " + (lvl - 1) + " passager(s))")).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());

            fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
            int costL2 = config != null ? config.cabinUpgradeCostLevel2 : 5000;
            int costL3 = config != null ? config.cabinUpgradeCostLevel3 : 15000;
            int costL4 = config != null ? config.cabinUpgradeCostLevel4 : 30000;
            int[] cabinCosts = {0, costL2, costL3, costL4};

            if (lvl >= 4) {
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lAMÉLIORATION MAXIMALE").decoration(TextDecoration.ITALIC, false));
            } else {
                int cost = cabinCosts[lvl];
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&eProchain niveau (Lvl " + (lvl + 1) + ") :").decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Capacité: &b" + (lvl + 1) + " places &a(+1 siège)").decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Coût: &6" + formatMoney(cost)).decoration(TextDecoration.ITALIC, false));
                lore.add(Component.empty());
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&d▶ Clic pour améliorer !").decoration(TextDecoration.ITALIC, false));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() == null || !(event.getInventory().getHolder() instanceof WorkshopGUIHolder)) {
            return;
        }

        event.setCancelled(true);

        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player))
            return;

        ItemStack currentItem = event.getCurrentItem();
        if (currentItem == null || currentItem.getType() == Material.AIR)
            return;

        int slot = event.getSlot();
        if (slot == 31) { // Close button
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.BLOCK_WOODEN_BUTTON_CLICK_ON, 0.5f, 1.0f);
            return;
        }

        int motorLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL, PersistentDataType.INTEGER, 1);
        int batteryLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BATTERY_LEVEL, PersistentDataType.INTEGER, 1);
        int exhaustLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_EXHAUST_LEVEL, PersistentDataType.INTEGER, 1);
        int cabinLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_CABIN_LEVEL, PersistentDataType.INTEGER, 1);
        int bagLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BAG_LEVEL, PersistentDataType.INTEGER, 0);
        int lightLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_LIGHT_LEVEL, PersistentDataType.INTEGER, 0);
        int magnetLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MAGNET_LEVEL, PersistentDataType.INTEGER, 0);
        int solarLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_SOLAR_LEVEL, PersistentDataType.INTEGER, 0);

        String prefix = plugin.getMessagesConfig().getString("prefix", "&8[&bMagicCarpet&8] ");

        if (slot == 10) { // Motor
            if (motorLvl >= 5) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cMoteur déjà au niveau maximum !"));
                return;
            }
            int cost = motorCosts[motorLvl];
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.MOTOR, motorLvl, motorLvl + 1, cost)) {
                motorLvl++;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_MOTOR_LEVEL, PersistentDataType.INTEGER, motorLvl);
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aMoteur amélioré au niveau &b" + motorLvl + " &a!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                
                // Update active session instantly
                CarpetSession session = plugin.getCarpetManager().getSession(player.getUniqueId());
                if (session != null) {
                    fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
                    player.setWalkSpeed((config != null ? config.walkSpeed : 0.35f) + (motorLvl - 1) * 0.05f);
                }
                
                open(player); // Refresh GUI
            }
        } else if (slot == 12) { // Battery
            if (batteryLvl >= 5) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cBatterie déjà au niveau maximum !"));
                return;
            }
            int cost = batteryCosts[batteryLvl];
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.BATTERY, batteryLvl, batteryLvl + 1, cost)) {
                batteryLvl++;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_BATTERY_LEVEL, PersistentDataType.INTEGER, batteryLvl);
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aBatterie améliorée au niveau &b" + batteryLvl + " &a!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                open(player); // Refresh GUI
            }
        } else if (slot == 14) { // Exhaust
            if (exhaustLvl >= 5) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cÉchappement déjà au niveau maximum !"));
                return;
            }
            int cost = exhaustCosts[exhaustLvl];
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.EXHAUST, exhaustLvl, exhaustLvl + 1, cost)) {
                exhaustLvl++;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_EXHAUST_LEVEL, PersistentDataType.INTEGER, exhaustLvl);
                
                // Automatically switch the active exhaust particle trail based on unlocked levels
                Particle newParticle = switch (exhaustLvl) {
                    case 2 -> Particle.FLAME;
                    case 3 -> Particle.SOUL_FIRE_FLAME;
                    case 4 -> Particle.DRAGON_BREATH;
                    case 5 -> Particle.TOTEM_OF_UNDYING;
                    default -> Particle.END_ROD;
                };
                player.getPersistentDataContainer().set(MagicCarpet.KEY_PARTICLE, PersistentDataType.STRING, newParticle.name());
                
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aÉchappement amélioré au niveau &b" + exhaustLvl + " &a! &7Sillage débloqué et équipé."));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                
                // Update active session instantly
                CarpetSession session = plugin.getCarpetManager().getSession(player.getUniqueId());
                if (session != null) {
                    session.reloadParticleFromContainer();
                }
                
                open(player); // Refresh GUI
            }
        } else if (slot == 16) { // Cabin
            if (cabinLvl >= 4) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cHabitacle déjà au niveau maximum !"));
                return;
            }
            fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
            int costL2 = config != null ? config.cabinUpgradeCostLevel2 : 5000;
            int costL3 = config != null ? config.cabinUpgradeCostLevel3 : 15000;
            int costL4 = config != null ? config.cabinUpgradeCostLevel4 : 30000;
            int[] cabinCosts = {0, costL2, costL3, costL4};
            int cost = cabinCosts[cabinLvl];
            
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.CABIN, cabinLvl, cabinLvl + 1, cost)) {
                cabinLvl++;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_CABIN_LEVEL, PersistentDataType.INTEGER, cabinLvl);
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aHabitacle amélioré au niveau &b" + cabinLvl + " &a!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                open(player);
            }
        } else if (slot == 19) { // Saddlebag
            if (bagLvl >= 3) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cCoffre volant déjà au niveau maximum !"));
                return;
            }
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.BAG, bagLvl, bagLvl + 1, bagCosts[bagLvl])) {
                bagLvl++;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_BAG_LEVEL, PersistentDataType.INTEGER, bagLvl);
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aCoffre volant débloqué/amélioré (&b" + (bagLvl * 9) + " slots&a) ! Utilisez &e/mc bag"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                open(player);
            }
        } else if (slot == 21) { // Light Aura
            if (lightLvl >= 1) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cPhare dynamique déjà débloqué !"));
                return;
            }
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.LIGHT, lightLvl, 1, lightCosts[0])) {
                player.getPersistentDataContainer().set(MagicCarpet.KEY_LIGHT_LEVEL, PersistentDataType.INTEGER, 1);
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aPhare dynamique débloqué ! Votre tapis éclaire désormais les grottes."));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                open(player);
            }
        } else if (slot == 23) { // Magnet
            if (magnetLvl >= 2) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cAimant déjà au niveau maximum !"));
                return;
            }
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.MAGNET, magnetLvl, magnetLvl + 1, magnetCosts[magnetLvl])) {
                magnetLvl++;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_MAGNET_LEVEL, PersistentDataType.INTEGER, magnetLvl);
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aAimant amélioré au niveau &b" + magnetLvl + " &a!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                open(player);
            }
        } else if (slot == 25) { // Solar
            if (solarLvl >= 2) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cPanneau Solaire déjà au niveau maximum !"));
                return;
            }
            if (tryUpgrade(player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType.SOLAR, solarLvl, solarLvl + 1, solarCosts[solarLvl])) {
                solarLvl++;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_SOLAR_LEVEL, PersistentDataType.INTEGER, solarLvl);
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&aPanneau Solaire amélioré au niveau &b" + solarLvl + " &a!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                open(player);
            }
        }
    }

    private ItemStack createUtilityItem(Material mat, String titleStr, String desc, int lvl, int maxLvl, int[] costs, String statLine) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize(titleStr + " &7- Lvl " + lvl + "/" + maxLvl)
                    .decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize(desc).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize(statLine).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            if (lvl >= maxLvl) {
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lAMÉLIORATION MAXIMALE").decoration(TextDecoration.ITALIC, false));
            } else {
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("  &7Coût: &6" + formatMoney(costs[lvl])).decoration(TextDecoration.ITALIC, false));
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&d▶ Clic pour améliorer !").decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createBagItem(int lvl) {
        return createUtilityItem(Material.CHEST, "&6&lCoffre Volant (Bag)", "&7Stockage embarqué accessible via /mc bag.", lvl, 3, bagCosts, "  &7Capacité: &b" + (lvl * 9) + " slots");
    }

    private ItemStack createLightItem(int lvl) {
        return createUtilityItem(Material.TORCH, "&e&lPhare Dynamique", "&7Éclaire automatiquement autour du tapis.", lvl, 1, lightCosts, "  &7État: " + (lvl > 0 ? "&aActif" : "&cVerrouillé"));
    }

    private ItemStack createMagnetItem(int lvl) {
        return createUtilityItem(Material.HOPPER, "&b&lAimant à Drops & XP", "&7Attire les objets et l'XP en plein vol.", lvl, 2, magnetCosts, "  &7Rayon: &b" + (lvl == 0 ? 0 : (lvl == 1 ? 3 : 5)) + " blocs");
    }

    private ItemStack createSolarItem(int lvl) {
        return createUtilityItem(Material.DAYLIGHT_DETECTOR, "&e&lPanneau Solaire", "&7Régénère l'énergie au soleil en extérieur.", lvl, 2, solarCosts, "  &7Régén: &b+" + (lvl * 0.5) + "/s");
    }

    private boolean tryUpgrade(Player player, fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent.UpgradeType type, int oldLvl, int newLvl, double cost) {
        fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent upgradeEvent =
                new fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent(player, type, oldLvl, newLvl, cost);
        Bukkit.getPluginManager().callEvent(upgradeEvent);
        if (upgradeEvent.isCancelled()) {
            return false;
        }
        return tryPay(player, upgradeEvent.getCost());
    }

    private boolean tryPay(Player player, double amount) {
        String prefix = plugin.getMessagesConfig().getString("prefix", "&8[&bMagicCarpet&8] ");
        if (plugin.getEconomy() != null && amount > 0) {
            double bal = plugin.getEconomy().getBalance(player);
            if (bal < amount) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cTu n'as pas assez d'argent ! &7(" + amount + "$ requis)"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.5f, 1.0f);
                return false;
            }
            net.milkbowl.vault.economy.EconomyResponse resp = plugin.getEconomy().withdrawPlayer(player, amount);
            if (resp == null || !resp.transactionSuccess()) {
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + "&cUne erreur est survenue lors de la transaction bancaire."));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.5f, 1.0f);
                return false;
            }
        }
        return true;
    }
}
