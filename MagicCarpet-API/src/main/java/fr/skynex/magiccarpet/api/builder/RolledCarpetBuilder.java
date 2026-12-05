package fr.skynex.magiccarpet.api.builder;

import fr.skynex.magiccarpet.api.MagicCarpetProvider;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class RolledCarpetBuilder {

    private Material material = Material.CYAN_STAINED_GLASS;
    private float speedBonus = 0.05f;
    private String name = "&b&lTapis Magique Enroulé";
    private int customModelData = 0;
    private final List<String> extraLore = new ArrayList<>();

    public static RolledCarpetBuilder create() {
        return new RolledCarpetBuilder();
    }

    public RolledCarpetBuilder material(Material material) {
        if (material != null) this.material = material;
        return this;
    }

    public RolledCarpetBuilder speedBonus(float speedBonus) {
        this.speedBonus = speedBonus;
        return this;
    }

    public RolledCarpetBuilder name(String name) {
        if (name != null) this.name = name;
        return this;
    }

    public RolledCarpetBuilder customModelData(int customModelData) {
        this.customModelData = customModelData;
        return this;
    }

    public RolledCarpetBuilder addLore(String line) {
        if (line != null) this.extraLore.add(line);
        return this;
    }

    public ItemStack build() {
        ItemStack item = MagicCarpetProvider.isReady()
                ? MagicCarpetProvider.get().createRolledCarpet(material, speedBonus, name)
                : new ItemStack(Material.CYAN_CARPET);

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (!MagicCarpetProvider.isReady()) {
                meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize(name).decoration(TextDecoration.ITALIC, false));
                meta.getPersistentDataContainer().set(new NamespacedKey("magiccarpet", "rolled_carpet"),
                        PersistentDataType.STRING, material.name() + ";" + speedBonus);
            }
            if (customModelData > 0) {
                meta.setCustomModelData(customModelData);
            }
            if (!extraLore.isEmpty()) {
                List<Component> lore = meta.hasLore() && meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                for (String l : extraLore) {
                    lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize(l).decoration(TextDecoration.ITALIC, false));
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
