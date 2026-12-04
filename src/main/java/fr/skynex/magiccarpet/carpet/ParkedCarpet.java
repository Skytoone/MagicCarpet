package fr.skynex.magiccarpet.carpet;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.util.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.UUID;

public class ParkedCarpet {

    private final UUID id;
    private final UUID ownerUuid;
    private final String ownerName;
    private final Location location;
    private final Material material;
    private final int customModelData;
    private final String glowColor;
    private final Particle particle;
    private final int motorLevel;

    private Display displayEntity;
    private TextDisplay hologramEntity;

    public ParkedCarpet(UUID id, UUID ownerUuid, String ownerName, Location location, Material material, int customModelData, String glowColor, Particle particle, int motorLevel) {
        this.id = id;
        this.ownerUuid = ownerUuid;
        this.ownerName = ownerName;
        this.location = location.clone();
        this.material = material;
        this.customModelData = customModelData;
        this.glowColor = glowColor;
        this.particle = particle;
        this.motorLevel = motorLevel;
    }

    public void spawn() {
        despawn();
        if (location.getWorld() == null) return;

        // 1. Spawn Display Entity
        Location spawnLoc = location.clone();
        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
        double offset = config != null ? config.renderingVerticalOffset : -0.05;
        spawnLoc.add(0, offset, 0);

        if (customModelData > 0) {
            ItemDisplay itemDisp = (ItemDisplay) spawnLoc.getWorld().spawnEntity(spawnLoc, EntityType.ITEM_DISPLAY);
            itemDisp.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            
            ItemStack stack = new ItemStack(material);
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setCustomModelData(customModelData);
                stack.setItemMeta(meta);
            }
            itemDisp.setItemStack(stack);
            this.displayEntity = itemDisp;
        } else {
            BlockDisplay blockDisp = (BlockDisplay) spawnLoc.getWorld().spawnEntity(spawnLoc, EntityType.BLOCK_DISPLAY);
            blockDisp.setBlock(Bukkit.createBlockData(material));
            this.displayEntity = blockDisp;
        }

        // Apply Glow and Full Brightness
        if (config == null || config.enableGlow) {
            displayEntity.setGlowing(true);
            String hexColor = glowColor != null ? glowColor : (config != null ? config.glowColor : "#00FFFF");
            hexColor = hexColor.replace("#", "");
            try {
                int rgb = Integer.parseInt(hexColor, 16);
                displayEntity.setGlowColorOverride(Color.fromRGB(rgb));
            } catch (Exception ignored) {}
        }

        try {
            displayEntity.setBrightness(new Display.Brightness(15, 15));
        } catch (Exception ignored) {}

        // Scale Transformation
        float size = config != null ? (float) config.defaultSize : 3.0f;
        float halfSize = size / 2.0f;
        Transformation trans;
        if (displayEntity instanceof BlockDisplay) {
            trans = new Transformation(
                new Vector3f(-halfSize, 0.0f, -halfSize),
                new AxisAngle4f(0, 0, 0, 1),
                new Vector3f(size, 0.05f, size),
                new AxisAngle4f(0, 0, 0, 1)
            );
        } else {
            trans = new Transformation(
                new Vector3f(0.0f, 0.0f, 0.0f),
                new AxisAngle4f(0, 0, 0, 1),
                new Vector3f(size, size, size),
                new AxisAngle4f(0, 0, 0, 1)
            );
        }
        displayEntity.setTransformation(trans);

        // 2. Spawn TextDisplay Hologram
        Location holoLoc = location.clone().add(0, 0.7, 0);
        this.hologramEntity = (TextDisplay) holoLoc.getWorld().spawnEntity(holoLoc, EntityType.TEXT_DISPLAY);
        
        String lines = "&b&lExposition &8» &d&lTapis de &f" + ownerName + "\n" +
                       "&7Vitesse Max: &eLvl " + motorLevel + "\n" +
                       "&8[Shift-Clic droit pour récupérer]";
        hologramEntity.text(ColorUtils.parse(lines));
        hologramEntity.setAlignment(TextDisplay.TextAlignment.CENTER);
        hologramEntity.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
        hologramEntity.setBillboard(Display.Billboard.CENTER);
        hologramEntity.setSeeThrough(false);
    }

    public void despawn() {
        if (displayEntity != null && displayEntity.isValid()) {
            displayEntity.remove();
        }
        if (hologramEntity != null && hologramEntity.isValid()) {
            hologramEntity.remove();
        }
        this.displayEntity = null;
        this.hologramEntity = null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Location getLocation() {
        return location;
    }

    public Material getMaterial() {
        return material;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public String getGlowColor() {
        return glowColor;
    }

    public Particle getParticle() {
        return particle;
    }

    public int getMotorLevel() {
        return motorLevel;
    }

    public Display getDisplayEntity() {
        return displayEntity;
    }

    public TextDisplay getHologramEntity() {
        return hologramEntity;
    }
}
