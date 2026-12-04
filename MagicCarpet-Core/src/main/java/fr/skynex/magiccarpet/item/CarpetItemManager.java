package fr.skynex.magiccarpet.item;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.util.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class CarpetItemManager implements Listener {

    private final MagicCarpet plugin;

    public CarpetItemManager(MagicCarpet plugin) {
        this.plugin = plugin;
        registerRecipe();
    }

    private void registerRecipe() {
        NamespacedKey key = new NamespacedKey(plugin, "rolled_carpet_recipe");
        if (Bukkit.getRecipe(key) != null) return;
        ItemStack result = createRolledCarpet(Material.CYAN_STAINED_GLASS, 0.05f, "&b&lTapis Magique Enroulé");
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(" F ", "CCC", " E ");
        recipe.setIngredient('F', Material.FEATHER);
        recipe.setIngredient('C', Material.CYAN_CARPET);
        recipe.setIngredient('E', Material.ENDER_PEARL);
        try {
            Bukkit.addRecipe(recipe);
        } catch (IllegalStateException ignored) {}
    }

    public ItemStack createRolledCarpet(Material styleMat, float speedBonus, String displayName) {
        ItemStack item = new ItemStack(Material.CYAN_CARPET);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(ColorUtils.parse(displayName).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    ColorUtils.parse("&7Style: &b" + styleMat.name()).decoration(TextDecoration.ITALIC, false),
                    ColorUtils.parse("&7Bonus Vitesse: &a+" + String.format("%.2f", speedBonus)).decoration(TextDecoration.ITALIC, false),
                    Component.empty(),
                    ColorUtils.parse("&e▶ Clic droit pour dérouler/invoquer !").decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(MagicCarpet.KEY_ROLLED_CARPET, PersistentDataType.STRING, styleMat.name() + ";" + speedBonus);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String data = item.getItemMeta().getPersistentDataContainer().get(MagicCarpet.KEY_ROLLED_CARPET, PersistentDataType.STRING);
        if (data == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!player.hasPermission("magiccarpet.use")) return;

        String[] parts = data.split(";");
        try {
            Material mat = Material.valueOf(parts[0]);
            plugin.getCarpetManager().setPlayerPreferredMaterial(player.getUniqueId(), mat);
            player.getPersistentDataContainer().set(MagicCarpet.KEY_MATERIAL, PersistentDataType.STRING, mat.name());
            if (parts.length >= 2) {
                float bonus = Float.parseFloat(parts[1]);
                player.getPersistentDataContainer().set(MagicCarpet.KEY_SPEED_BONUS, PersistentDataType.FLOAT, bonus);
            }
        } catch (Exception ignored) {}

        plugin.getCarpetManager().toggleCarpet(player);
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_ELYTRA, 0.8f, 1.2f);
    }
}
