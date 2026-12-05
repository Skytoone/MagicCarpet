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
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CarpetGUI implements Listener {

    private final Map<Integer, Material> slotMaterialMap = new HashMap<>();
    private final Map<Integer, String> slotPermissionMap = new HashMap<>();
    private final Map<Integer, Particle> slotParticleMap = new HashMap<>();
    private final Map<Integer, String> slotGlowColorMap = new HashMap<>();
    private final Map<Integer, List<String>> slotLoreMap = new HashMap<>();
    private final Map<Integer, Integer> slotCustomModelDataMap = new HashMap<>();
    private final Map<Integer, String> slotCustomItemMap = new HashMap<>();
    
    private String guiTitleString = "&d&lCarpet Styles";
    private int guiSize = 45;
    private Material fillerMaterial = Material.BLACK_STAINED_GLASS_PANE;
    
    // Sounds
    private String soundOpen = "BLOCK_CHEST_OPEN";
    private String soundSelect = "ENTITY_EXPERIENCE_ORB_PICKUP";
    private String soundDeny = "ENTITY_VILLAGER_NO";

    public CarpetGUI() {
        reloadFromConfig();
    }

    public void reloadFromConfig() {
        slotMaterialMap.clear();
        slotPermissionMap.clear();
        slotParticleMap.clear();
        slotGlowColorMap.clear();
        slotLoreMap.clear();
        slotCustomModelDataMap.clear();
        slotCustomItemMap.clear();
        
        FileConfiguration config = MagicCarpet.getInstance().getGuiConfig();
        if (config == null)
            return;

        this.guiTitleString = config.getString("title", "&d&lCarpet Styles");
        this.guiSize = config.getInt("size", 45);

        String fillMatStr = config.getString("filler-item.material", "BLACK_STAINED_GLASS_PANE");
        this.fillerMaterial = Material.getMaterial(fillMatStr);
        if (this.fillerMaterial == null)
            this.fillerMaterial = Material.BLACK_STAINED_GLASS_PANE;

        // Load Sounds
        this.soundOpen = config.getString("sounds.open", "BLOCK_CHEST_OPEN");
        this.soundSelect = config.getString("sounds.select", "ENTITY_EXPERIENCE_ORB_PICKUP");
        this.soundDeny = config.getString("sounds.deny", "ENTITY_VILLAGER_NO");

        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                try {
                    int slot = Integer.parseInt(key);
                    String matStr = itemsSection.getString(key + ".material", "STONE");
                    Material mat = Material.getMaterial(matStr);
                    if (mat == null && matStr.contains(":")) {
                        ItemStack customStack = fr.skynex.magiccarpet.hook.CustomItemResolver.resolve(matStr);
                        if (customStack != null) {
                            mat = customStack.getType();
                            slotCustomItemMap.put(slot, matStr);
                        }
                    }
                    if (mat != null) {
                        slotMaterialMap.put(slot, mat);
                        
                        // Load optional permission node
                        String perm = itemsSection.getString(key + ".permission");
                        if (perm != null && !perm.isEmpty()) {
                            slotPermissionMap.put(slot, perm);
                        }

                        // Load Lore
                        List<String> lore = itemsSection.getStringList(key + ".lore");
                        if (lore != null && !lore.isEmpty()) {
                            slotLoreMap.put(slot, lore);
                        }

                        // Load Particle
                        String particleStr = itemsSection.getString(key + ".particle");
                        if (particleStr != null && !particleStr.isEmpty()) {
                            try {
                                Particle particle = Particle.valueOf(particleStr.toUpperCase());
                                slotParticleMap.put(slot, particle);
                            } catch (Exception ignored) {}
                        }

                        // Load optional glow color override
                        String glowStr = itemsSection.getString(key + ".glow-color");
                        if (glowStr != null && !glowStr.isEmpty()) {
                            slotGlowColorMap.put(slot, glowStr);
                        }

                        // Load optional CustomModelData
                        int customModelData = itemsSection.getInt(key + ".custom-model-data", 0);
                        if (customModelData > 0) {
                            slotCustomModelDataMap.put(slot, customModelData);
                        }
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    public void open(Player player) {
        Component titleComponent = LegacyComponentSerializer.legacyAmpersand().deserialize(guiTitleString);
        Inventory inv = Bukkit.createInventory(new CarpetGUIHolder(), guiSize, titleComponent);

        ItemStack filler = new ItemStack(fillerMaterial);
        ItemMeta fillerMeta = filler.getItemMeta();
        if (fillerMeta != null) {
            FileConfiguration config = MagicCarpet.getInstance().getGuiConfig();
            String name = config.getString("filler-item.name", " ");
            fillerMeta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize(name));
            filler.setItemMeta(fillerMeta);
        }

        for (int i = 0; i < guiSize; i++) {
            inv.setItem(i, filler);
        }

        FileConfiguration config = MagicCarpet.getInstance().getGuiConfig();
        ConfigurationSection itemsSection = config.getConfigurationSection("items");

        for (Map.Entry<Integer, Material> entry : slotMaterialMap.entrySet()) {
            ItemStack item = new ItemStack(entry.getValue());
            ItemMeta meta = item.getItemMeta();
            if (meta != null && itemsSection != null) {
                String itemName = itemsSection.getString(entry.getKey() + ".name", formatName(entry.getValue().name()));
                meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize(itemName)
                        .decoration(TextDecoration.ITALIC, false));
                
                // Apply CustomModelData to GUI Icon if present
                Integer cmd = slotCustomModelDataMap.get(entry.getKey());
                if (cmd != null && cmd > 0) {
                    meta.setCustomModelData(cmd);
                }
                
                // Apply Lore
                List<String> loreList = slotLoreMap.get(entry.getKey());
                if (loreList != null) {
                    List<Component> componentLore = new ArrayList<>();
                    for (String line : loreList) {
                        componentLore.add(LegacyComponentSerializer.legacyAmpersand().deserialize(line)
                                .decoration(TextDecoration.ITALIC, false));
                    }
                    meta.lore(componentLore);
                }

                item.setItemMeta(meta);
            }
            inv.setItem(entry.getKey(), item);
        }

        player.openInventory(inv);
        playSound(player, soundOpen, 0.5f, 1.0f);
    }

    private void playSound(Player p, String soundName, float vol, float pitch) {
        Sound sound = MagicCarpet.getInstance().parseSound(soundName);
        if (sound != null) {
            p.playSound(p.getLocation(), sound, vol, pitch);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() == null || !(event.getInventory().getHolder() instanceof CarpetGUIHolder)) {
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

        Material selected = slotMaterialMap.get(event.getSlot());
        if (selected != null) {
            
            // --- PERMISSION VERIFICATION ---
            String permNeeded = slotPermissionMap.get(event.getSlot());
            if (permNeeded != null && !player.hasPermission(permNeeded)) {
                playSound(player, soundDeny, 0.5f, 1.0f);
                
                FileConfiguration msgConfig = MagicCarpet.getInstance().getMessagesConfig();
                String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                String noPermRaw = msgConfig.getString("style-no-permission", "&cTu n'as pas le droit d'utiliser ce style !");
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + noPermRaw));
                
                player.closeInventory();
                return;
            }

            String customItemId = slotCustomItemMap.get(event.getSlot());
            fr.skynex.magiccarpet.api.events.CarpetStyleChangeEvent styleEvent =
                    new fr.skynex.magiccarpet.api.events.CarpetStyleChangeEvent(player, selected, customItemId);
            Bukkit.getPluginManager().callEvent(styleEvent);
            if (styleEvent.isCancelled()) {
                player.closeInventory();
                return;
            }

            // Persistent save on player for reboots
            player.getPersistentDataContainer().set(MagicCarpet.KEY_MATERIAL, PersistentDataType.STRING,
                    selected.name());

            // Persistent Particle Save
            Particle selectedParticle = slotParticleMap.get(event.getSlot());
            if (selectedParticle != null) {
                player.getPersistentDataContainer().set(MagicCarpet.KEY_PARTICLE, PersistentDataType.STRING,
                        selectedParticle.name());
            } else {
                player.getPersistentDataContainer().remove(MagicCarpet.KEY_PARTICLE); // Default
            }

            // Persistent Glow Color Save
            String selectedGlow = slotGlowColorMap.get(event.getSlot());
            if (selectedGlow != null) {
                player.getPersistentDataContainer().set(MagicCarpet.KEY_GLOW_COLOR, PersistentDataType.STRING,
                        selectedGlow);
            } else {
                player.getPersistentDataContainer().remove(MagicCarpet.KEY_GLOW_COLOR); // Default
            }

            // Persistent Custom Model Data Save
            Integer selectedCmd = slotCustomModelDataMap.get(event.getSlot());
            if (selectedCmd != null && selectedCmd > 0) {
                player.getPersistentDataContainer().set(MagicCarpet.KEY_CUSTOM_MODEL_DATA, PersistentDataType.INTEGER,
                        selectedCmd);
            } else {
                player.getPersistentDataContainer().remove(MagicCarpet.KEY_CUSTOM_MODEL_DATA);
            }

            // Persistent Custom Item ID (Nexo/Oraxen/ItemsAdder) Save
            if (customItemId != null) {
                player.getPersistentDataContainer().set(MagicCarpet.KEY_CUSTOM_ITEM_ID, PersistentDataType.STRING, customItemId);
            } else {
                player.getPersistentDataContainer().remove(MagicCarpet.KEY_CUSTOM_ITEM_ID);
            }

            // Store preference in cached manager
            MagicCarpet.getInstance().getCarpetManager().setPlayerPreferredMaterial(player.getUniqueId(), selected);

            // Update current active session instantly if it exists
            CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
            if (session != null) {
                // Rebuilds/Updates rendering engine dynamically (switches ItemDisplay / BlockDisplay as needed)
                session.reloadVisualFromContainer();
                // Force update particle type logic
                session.reloadParticleFromContainer();
                // Force update glow color logic
                session.reloadGlowFromContainer();
            }

            playSound(player, soundSelect, 0.5f, 1.5f);

            // Load confirmation from messages.yml
            FileConfiguration msgConfig = MagicCarpet.getInstance().getMessagesConfig();
            String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
            String rawMsg = msgConfig.getString("style-updated", "&a✅ Style de tapis mis à jour !");
            player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + rawMsg));

            player.closeInventory();
        }
    }

    private String formatName(String enumName) {
        String formatted = enumName.replace("_", " ").toLowerCase();
        return Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1);
    }
}
