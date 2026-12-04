package fr.skynex.magiccarpet.gui;

import fr.skynex.magiccarpet.MagicCarpet;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Base64;

public class CarpetBagGUI implements Listener {

    public static class BagHolder implements InventoryHolder {
        @Override
        public @NotNull Inventory getInventory() {
            return Bukkit.createInventory(null, 9);
        }
    }

    public void open(Player player) {
        int bagLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BAG_LEVEL, PersistentDataType.INTEGER, 0);
        if (bagLvl <= 0) {
            player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse("&c[MagicCarpet] &fDébloquez le Coffre Volant dans &e/mc workshop &f!"));
            return;
        }
        int slots = Math.min(27, bagLvl * 9);
        Component title = LegacyComponentSerializer.legacyAmpersand().deserialize("&6&lCoffre Volant &8(" + slots + " slots)");
        Inventory inv = Bukkit.createInventory(new BagHolder(), slots, title);

        String encoded = player.getPersistentDataContainer().get(MagicCarpet.KEY_BAG_DATA, PersistentDataType.STRING);
        if (encoded != null && !encoded.isEmpty()) {
            try {
                byte[] raw = Base64.getDecoder().decode(encoded);
                try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
                    int len = in.readInt();
                    for (int i = 0; i < Math.min(len, slots); i++) {
                        int itemLen = in.readInt();
                        if (itemLen > 0) {
                            byte[] itemBytes = new byte[itemLen];
                            in.readFully(itemBytes);
                            inv.setItem(i, ItemStack.deserializeBytes(itemBytes));
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.6f, 1.1f);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof BagHolder)) return;
        if (!(event.getPlayer() instanceof Player player)) return;

        Inventory inv = event.getInventory();
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(baos)) {
                out.writeInt(inv.getSize());
                for (int i = 0; i < inv.getSize(); i++) {
                    ItemStack item = inv.getItem(i);
                    if (item == null || item.getType().isAir()) {
                        out.writeInt(0);
                    } else {
                        byte[] bytes = item.serializeAsBytes();
                        out.writeInt(bytes.length);
                        out.write(bytes);
                    }
                }
            }
            String encoded = Base64.getEncoder().encodeToString(baos.toByteArray());
            player.getPersistentDataContainer().set(MagicCarpet.KEY_BAG_DATA, PersistentDataType.STRING, encoded);
            player.playSound(player.getLocation(), Sound.BLOCK_CHEST_CLOSE, 0.5f, 1.1f);
        } catch (Exception ignored) {}
    }
}
