package fr.skynex.magiccarpet.carpet;

import fr.skynex.magiccarpet.MagicCarpet;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import org.bukkit.persistence.PersistentDataType;
import org.bukkit.boss.BossBar;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import java.util.*;

public class CarpetSession {

    private final UUID playerUUID;
    private Display displayEntity;
    private boolean active;

    // Dynamic settings
    private float originalWalkSpeed = 0.2f;
    private Particle currentParticle = Particle.END_ROD;

    // Physical collision handling
    private Location carpetCenterLoc;
    private final Map<Block, BlockData> overriddenBlocks = new HashMap<>();
    private int jumpTicks = 0;

    // Performance caching
    private final Location lastSentLoc = new Location(null, 0, 0, 0);
    private final Location reusableVisualLoc = new Location(null, 0, 0, 0);
    private final Location reusablePartLoc1 = new Location(null, 0, 0, 0);
    private final Location reusablePartLoc2 = new Location(null, 0, 0, 0);
    private final Location reusableCheckLoc = new Location(null, 0, 0, 0);
    private final Set<Block> desiredBlocks = new HashSet<>(12, 1.0f);
    private final List<Block> reusableObsoleteBlocks = new ArrayList<>();
    private final Vector3f reusableTranslation = new Vector3f();
    private final Vector3f reusableScale = new Vector3f();
    private final AxisAngle4f reusableRotation = new AxisAngle4f();
    private final AxisAngle4f reusableIdentityRotation = new AxisAngle4f(0, 0, 0, 1);
    private int wgCheckTicks = 0;
    private boolean lastWgAllowed = true;
    private int lastBlockX = Integer.MIN_VALUE;
    private int lastBlockY = Integer.MIN_VALUE;
    private int lastBlockZ = Integer.MIN_VALUE;
    private boolean isMoving = false;

    // --- Animation Metrics ---
    private int ageTicks = 0;
    private float lastYaw = 0.0f;
    private float currentRoll = 0.0f; // Lateral banking (Tilt)
    private float size = 3.0f;

    // --- Limits & Security ---
    private int idleTicks = 0;
    private int idleDespawnSeconds = 300;
    private double verticalOffset = -0.05;

    // --- Fuel/Energy System ---
    private boolean energyEnabled = false;
    private double currentEnergy = 100.0;
    private double maxEnergy = 100.0;
    private double drainMoving = 1.0;
    private double drainStationary = 0.2;
    private BossBar energyBar = null;
    private int lastEnergyPercent = -1;

    // --- Autopilot ---
    private Location autopilotTarget = null;
    private boolean autopilotActive = false;

    // --- Tandem Flight ---
    private final List<UUID> passengerUUIDs = new ArrayList<>();
    private final List<org.bukkit.entity.ArmorStand> passengerSeats = new ArrayList<>();

    // --- Acrobatics ---
    private int boostTicksRemaining = 0;
    private int boostCooldownTicks = 0;
    private int rollTicksRemaining = 0;
    private int rollCooldownTicks = 0;

    // --- New Features (Bag Visual, Light, Follow) ---
    private BlockDisplay bagDisplay = null;
    private Block lastLightBlock = null;
    private UUID followTargetUUID = null;

    public CarpetSession(Player player) {
        this.playerUUID = player.getUniqueId();
        this.active = true;
        this.lastYaw = player.getLocation().getYaw();

        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();

        // --- Load Fuel/Energy System ---
        if (config != null && config.energyEnabled) {
            this.energyEnabled = true;
            this.maxEnergy = config.maxEnergy;
            this.drainMoving = config.energyDrainPerSecond;
            this.drainStationary = config.energyDrainWhileStationary;

            Double storedEnergy = player.getPersistentDataContainer().get(MagicCarpet.KEY_ENERGY,
                    PersistentDataType.DOUBLE);
            if (storedEnergy != null) {
                this.currentEnergy = storedEnergy;
            } else {
                this.currentEnergy = this.maxEnergy;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE,
                        this.maxEnergy);
            }

            // Auto shutdown if already dry
            if (this.currentEnergy <= 0.0) {
                this.active = false;
                return; // Skip activation
            }

            String barTitle = config.energyBossBarTitle;
            String barColorStr = config.energyBossBarColor;
            String barStyleStr = config.energyBossBarStyle;

            BarColor color = BarColor.PINK;
            try {
                color = BarColor.valueOf(barColorStr.toUpperCase());
            } catch (Exception ignored) {
            }
            BarStyle style = BarStyle.SOLID;
            try {
                style = BarStyle.valueOf(barStyleStr.toUpperCase());
            } catch (Exception ignored) {
            }

            String formattedTitle = formatBossBarTitle(barTitle, this.currentEnergy);
            this.energyBar = Bukkit.createBossBar(formattedTitle, color, style);
            this.energyBar.setProgress(Math.max(0.0, Math.min(1.0, this.currentEnergy / this.maxEnergy)));
            this.energyBar.addPlayer(player);
        }

        // Fetch Player PDC upgrade values
        int motorLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL,
                PersistentDataType.INTEGER, 1);

        // --- Variable Velocity Management ---
        float speedBonus = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_SPEED_BONUS, PersistentDataType.FLOAT, 0.0f);
        float mult = fr.skynex.magiccarpet.api.MagicCarpetProvider.isReady()
                ? fr.skynex.magiccarpet.api.MagicCarpetProvider.get().getSpeedMultiplier(player) : 1.0f;
        float customSpeed = ((config != null ? config.walkSpeed : 0.35f) + (motorLvl - 1) * 0.05f + speedBonus) * mult;
        customSpeed = Math.max(0.05f, Math.min(1.0f, customSpeed));

        float capturedSpeed = player.getWalkSpeed();
        if (capturedSpeed > 0.30f || Math.abs(capturedSpeed - customSpeed) < 0.001f) {
            this.originalWalkSpeed = 0.2f;
        } else {
            this.originalWalkSpeed = capturedSpeed;
        }
        player.setWalkSpeed(customSpeed);

        // --- Load Limits & Security ---
        this.idleDespawnSeconds = config != null ? config.limitsIdleDespawnSeconds : 300;
        this.verticalOffset = config != null ? config.renderingVerticalOffset : -0.05;

        // --- Initial Particle Seed ---
        reloadParticleFromContainer();

        // Initialize the entity geometry directly beneath feet
        this.carpetCenterLoc = player.getLocation().clone();
        this.carpetCenterLoc.setY(Math.floor(player.getLocation().getY()));

        spawnVisual(player);
        updatePhysicalBlocks();
    }

    public void reloadParticleFromContainer() {
        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null || !player.isOnline())
            return;

        String partStr = player.getPersistentDataContainer().get(MagicCarpet.KEY_PARTICLE, PersistentDataType.STRING);
        if (partStr != null) {
            try {
                Particle p = Particle.valueOf(partStr.toUpperCase());
                this.currentParticle = p;
                return;
            } catch (Exception ignored) {
            }
        }
        this.currentParticle = Particle.END_ROD; // Default fallback
    }

    public void reloadGlowFromContainer() {
        if (displayEntity == null || !displayEntity.isValid())
            return;

        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null || !player.isOnline())
            return;

        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
        boolean glowEnabled = config == null || config.enableGlow;

        if (!glowEnabled) {
            displayEntity.setGlowing(false);
            return;
        }

        displayEntity.setGlowing(true);

        // Look up persistence container for per-style override
        String containerColor = player.getPersistentDataContainer().get(MagicCarpet.KEY_GLOW_COLOR,
                PersistentDataType.STRING);
        String hexColor = containerColor;

        // Fallback to global config
        if (hexColor == null || hexColor.isEmpty()) {
            hexColor = config != null ? config.glowColor : "#00FFFF";
        }

        hexColor = hexColor.replace("#", "");
        try {
            int rgb = Integer.parseInt(hexColor, 16);
            displayEntity.setGlowColorOverride(Color.fromRGB(rgb));
        } catch (Exception ignored) {
        }
    }

    private void spawnVisual(Player player) {
        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();

        // Check if player has a custom model data preference
        String customItemId = player.getPersistentDataContainer().get(MagicCarpet.KEY_CUSTOM_ITEM_ID, PersistentDataType.STRING);
        Integer customModelData = player.getPersistentDataContainer().get(MagicCarpet.KEY_CUSTOM_MODEL_DATA,
                PersistentDataType.INTEGER);
        int customModelVal = (customModelData != null) ? customModelData : 0;
        boolean isCustomModel = (customModelVal > 0) || (customItemId != null && !customItemId.isEmpty());

        // Spawning appropriate EntityType
        if (isCustomModel) {
            ItemDisplay itemDisp = (ItemDisplay) player.getWorld().spawnEntity(
                    carpetCenterLoc.clone().add(0, this.verticalOffset, 0), EntityType.ITEM_DISPLAY);
            // Standard fixed orientation makes it parallel to the ground
            itemDisp.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            this.displayEntity = itemDisp;
        } else {
            this.displayEntity = (BlockDisplay) player.getWorld().spawnEntity(
                    carpetCenterLoc.clone().add(0, this.verticalOffset, 0), EntityType.BLOCK_DISPLAY);
        }

        // --- LIGHTING RENDERING ENGINE ---
        if (config == null || config.renderingForceFullBrightness) {
            try {
                displayEntity.setBrightness(new org.bukkit.entity.Display.Brightness(15, 15));
            } catch (NoClassDefFoundError | Exception ignored) {
            }
        }

        String matName = config != null ? config.defaultMaterial : "CYAN_STAINED_GLASS";
        // Prioritize player preferred material stored within runtime cache
        Material material = MagicCarpet.getInstance().getCarpetManager().getPlayerPreferredMaterial(playerUUID);
        if (material == null) {
            material = Material.getMaterial(matName);
            if (material == null)
                material = Material.CYAN_STAINED_GLASS;
        }

        applyVisualItem(material, customModelVal);

        // --- GLOW COMPOSITING OVERLAY ---
        reloadGlowFromContainer();

        this.size = config != null ? (float) config.defaultSize : 3.0f;

        // Seed unroll scale (flattened Z) for smooth unroll introduction
        float finalSize = this.size;
        float halfSize = finalSize / 2.0f;
        Transformation initialTrans;
        if (displayEntity instanceof BlockDisplay) {
            initialTrans = new Transformation(
                    new Vector3f(-halfSize, 0.0f, 0.0f),
                    new AxisAngle4f(0, 0, 0, 1),
                    new Vector3f(finalSize, 0.05f, 0.05f),
                    new AxisAngle4f(0, 0, 0, 1));
        } else {
            initialTrans = new Transformation(
                    new Vector3f(0, 0, 0),
                    new AxisAngle4f(0, 0, 0, 1),
                    new Vector3f(finalSize, finalSize, 0.05f),
                    new AxisAngle4f(0, 0, 0, 1));
        }
        displayEntity.setTransformation(initialTrans);
        displayEntity.setInterpolationDuration(0);

        int bagLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BAG_LEVEL, PersistentDataType.INTEGER, 0);
        if (bagLvl > 0) {
            spawnBagDisplay(carpetCenterLoc);
        }

        fr.skynex.magiccarpet.util.FoliaScheduler.runLater(MagicCarpet.getInstance(), player, () -> {
            if (displayEntity == null || !displayEntity.isValid())
                return;

            Transformation finalTrans;
            if (displayEntity instanceof BlockDisplay) {
                finalTrans = new Transformation(
                        new Vector3f(-halfSize, 0.0f, -halfSize), // Spatial centering
                        new AxisAngle4f(0, 0, 0, 1),
                        new Vector3f(finalSize, 0.05f, finalSize), // Flattened block
                        new AxisAngle4f(0, 0, 0, 1));
            } else {
                // ItemDisplay: pivot centered naturally, scale uniformly
                finalTrans = new Transformation(
                        new Vector3f(0.0f, 0.0f, 0.0f),
                        new AxisAngle4f(0, 0, 0, 1),
                        new Vector3f(finalSize, finalSize, finalSize),
                        new AxisAngle4f(0, 0, 0, 1));
            }

            displayEntity.setInterpolationDuration(10); // Smooth interpolate across 10 ticks
            displayEntity.setInterpolationDelay(0);
            displayEntity.setTransformation(finalTrans);
        }, 1L);

        displayEntity.setTeleportDuration(1);
    }

    private void applyVisualItem(Material material, int customModelData) {
        Player p = Bukkit.getPlayer(playerUUID);
        String customItemId = p != null ? p.getPersistentDataContainer().get(MagicCarpet.KEY_CUSTOM_ITEM_ID, PersistentDataType.STRING) : null;
        ItemStack resolvedCustom = customItemId != null ? fr.skynex.magiccarpet.hook.CustomItemResolver.resolve(customItemId) : null;
        if (displayEntity instanceof BlockDisplay blockDisp) {
            blockDisp.setBlock(Bukkit.createBlockData(material));
        } else if (displayEntity instanceof ItemDisplay itemDisp) {
            if (resolvedCustom != null) {
                itemDisp.setItemStack(resolvedCustom);
            } else {
                ItemStack stack = new ItemStack(material);
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    if (customModelData > 0) {
                        meta.setCustomModelData(customModelData);
                    }
                    stack.setItemMeta(meta);
                }
                itemDisp.setItemStack(stack);
            }
        }
    }

    public void reloadVisualFromContainer() {
        if (displayEntity == null || !displayEntity.isValid())
            return;

        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null || !player.isOnline())
            return;

        String customItemId = player.getPersistentDataContainer().get(MagicCarpet.KEY_CUSTOM_ITEM_ID, PersistentDataType.STRING);
        Integer customModelData = player.getPersistentDataContainer().get(MagicCarpet.KEY_CUSTOM_MODEL_DATA,
                PersistentDataType.INTEGER);
        int customModelVal = (customModelData != null) ? customModelData : 0;
        boolean isCustomModel = (customModelVal > 0) || (customItemId != null && !customItemId.isEmpty());

        boolean currentIsItem = (displayEntity instanceof ItemDisplay);
        boolean currentIsBlock = (displayEntity instanceof BlockDisplay);

        boolean needsRebuild = (isCustomModel && !currentIsItem) || (!isCustomModel && !currentIsBlock);

        if (needsRebuild) {
            // Rebuild entity dynamically to swap underlying entity model framework
            displayEntity.remove();
            spawnVisual(player);

            // Force immediate final size scaling to prevent glitch scaling jumps
            float finalScale = this.size;
            float halfSize = finalScale / 2.0f;

            Transformation finalTrans;
            if (displayEntity instanceof BlockDisplay) {
                finalTrans = new Transformation(
                        new Vector3f(-halfSize, 0.0f, -halfSize),
                        new AxisAngle4f(0, 0, 0, 1),
                        new Vector3f(finalScale, 0.05f, finalScale),
                        new AxisAngle4f(0, 0, 0, 1));
            } else {
                finalTrans = new Transformation(
                        new Vector3f(0.0f, 0.0f, 0.0f),
                        new AxisAngle4f(0, 0, 0, 1),
                        new Vector3f(finalScale, finalScale, finalScale),
                        new AxisAngle4f(0, 0, 0, 1));
            }
            displayEntity.setTransformation(finalTrans);
            displayEntity.setInterpolationDuration(0);
        } else {
            fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
            Material mat = MagicCarpet.getInstance().getCarpetManager().getPlayerPreferredMaterial(playerUUID);
            if (mat == null) {
                String matName = config != null ? config.defaultMaterial : "CYAN_STAINED_GLASS";
                mat = Material.getMaterial(matName);
                if (mat == null)
                    mat = Material.CYAN_STAINED_GLASS;
            }
            applyVisualItem(mat, customModelVal);
        }
    }

    public void update() {
        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null || !player.isOnline() || displayEntity == null || !displayEntity.isValid()) {
            active = false;
            return;
        }

        Location playerLoc = player.getLocation();
        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();

        // --- WORLD TRANSITION DETECTION ---
        if (!playerLoc.getWorld().equals(carpetCenterLoc.getWorld())) {
            restoreAllBlocks();
            if (displayEntity != null && displayEntity.isValid()) {
                displayEntity.remove();
            }
            carpetCenterLoc = playerLoc.clone();
            carpetCenterLoc.setY(Math.floor(playerLoc.getY()));
            spawnVisual(player);
            updatePhysicalBlocks();
        }

        // --- PERIODIC ENERGY PERSISTENCE (Every 5 seconds / 100 ticks) ---
        if (this.energyEnabled && ageTicks % 100 == 0) {
            player.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, this.currentEnergy);
        }

        // --- AUTOPILOT POSITION COMPUTATION ---
        if (autopilotActive && autopilotTarget != null) {
            if (!autopilotTarget.getWorld().equals(player.getWorld())) {
                stopAutopilot();
            } else {
                double speed = config != null ? config.autopilotSpeed : 0.2;
                org.bukkit.util.Vector targetDir = autopilotTarget.toVector().subtract(carpetCenterLoc.toVector());
                double dist = targetDir.length();
                if (dist <= speed) {
                    // Reached target
                    carpetCenterLoc.setX(autopilotTarget.getX());
                    carpetCenterLoc.setY(autopilotTarget.getY());
                    carpetCenterLoc.setZ(autopilotTarget.getZ());
                    reusableCheckLoc.setWorld(carpetCenterLoc.getWorld());
                    reusableCheckLoc.setX(carpetCenterLoc.getX());
                    reusableCheckLoc.setY(carpetCenterLoc.getY() + 0.05);
                    reusableCheckLoc.setZ(carpetCenterLoc.getZ());
                    reusableCheckLoc.setYaw(playerLoc.getYaw());
                    reusableCheckLoc.setPitch(playerLoc.getPitch());
                    player.teleport(reusableCheckLoc);
                    stopAutopilot();

                    org.bukkit.configuration.file.FileConfiguration msgConfig = MagicCarpet.getInstance()
                            .getMessagesConfig();
                    String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                    player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(
                            prefix + msgConfig.getString("autopilot-reached", "&aAutopilot reached destination!")));
                } else {
                    if (dist > 0.0001) {
                        targetDir.normalize();
                    }

                    // Simple Raycast Check to soar above obstacles (allocation-free)
                    reusableCheckLoc.setWorld(carpetCenterLoc.getWorld());
                    reusableCheckLoc.setX(carpetCenterLoc.getX() + targetDir.getX() * 1.5);
                    reusableCheckLoc.setY(carpetCenterLoc.getY() + targetDir.getY() * 1.5);
                    reusableCheckLoc.setZ(carpetCenterLoc.getZ() + targetDir.getZ() * 1.5);
                    if (reusableCheckLoc.getBlock().getType().isSolid()) {
                        targetDir.setY(targetDir.getY() + 0.35);
                        if (targetDir.lengthSquared() > 0) {
                            targetDir.normalize();
                        }
                    }

                    org.bukkit.util.Vector step = targetDir.multiply(speed);
                    carpetCenterLoc.add(step);

                    reusableCheckLoc.setWorld(carpetCenterLoc.getWorld());
                    reusableCheckLoc.setX(carpetCenterLoc.getX());
                    reusableCheckLoc.setY(carpetCenterLoc.getY() + 0.05);
                    reusableCheckLoc.setZ(carpetCenterLoc.getZ());
                    if (targetDir.lengthSquared() > 0) {
                        reusableCheckLoc.setDirection(targetDir);
                    }
                    player.teleport(reusableCheckLoc);

                    if (this.energyEnabled && ageTicks % 20 == 0) {
                        double extraDrain = ((config != null ? config.autopilotEnergyDrainMultiplier : 1.5) - 1.0)
                                * this.drainMoving;
                        int batteryLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BATTERY_LEVEL,
                                PersistentDataType.INTEGER, 1);
                        extraDrain = extraDrain * (1.0 - (batteryLvl - 1) * 0.15);
                        this.currentEnergy = Math.max(0.0, this.currentEnergy - extraDrain);
                    }
                }
            }
        }

        // Lateral Translation: Lock to positional coordinates
        double newX = playerLoc.getX();
        double newZ = playerLoc.getZ();
        double newY = carpetCenterLoc.getY();

        if (autopilotActive && autopilotTarget != null) {
            newX = carpetCenterLoc.getX();
            newY = carpetCenterLoc.getY();
            newZ = carpetCenterLoc.getZ();
        } else {
            // VERTICAL HEIGHT SYNCHRONIZATION (Y) - Anti-desync logic

            // 1. Active Descent (Sneak operation)
            if (player.isSneaking()) {
                newY -= 0.20;
                jumpTicks = 0;
                if (playerLoc.getY() < newY) {
                    newY = playerLoc.getY();
                }
            }
            // 2. Active Ascent (Jump-trigger elevation detected)
            else if (playerLoc.getY() > newY + 0.05) {
                newY = playerLoc.getY();
                jumpTicks = 8;
            }

            if (jumpTicks > 0) {
                jumpTicks--;
            } else if (playerLoc.getY() < newY) {
                newY = playerLoc.getY();
            }
        }

        // --- DYNAMIC REGION & CLAIM LOCK MONITORING ---
        if (--wgCheckTicks <= 0) {
            wgCheckTicks = 10;
            lastWgAllowed = fr.skynex.magiccarpet.hook.ClaimManager.isFlightAllowed(player, playerLoc);
        }
        if (!lastWgAllowed) {
            this.active = false;
            org.bukkit.configuration.file.FileConfiguration msgConfig = MagicCarpet.getInstance().getMessagesConfig();
            String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
            String msg = msgConfig.getString("worldguard-blocked", "&c⚡ Flight is restricted in this region!");
            player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + msg));
            return;
        }

        // --- ALTITUDE BOUNDARIES ENFORCEMENT ---
        double maxHeight = config != null ? config.limitsMaxHeight : 320.0;
        double minHeight = config != null ? config.limitsMinHeight : -64.0;

        if (newY > maxHeight) {
            newY = maxHeight;
            // Gently snap player back to safe ceiling if escaping via jump vector
            if (playerLoc.getY() > maxHeight + 0.05) {
                reusableCheckLoc.setWorld(playerLoc.getWorld());
                reusableCheckLoc.setX(playerLoc.getX());
                reusableCheckLoc.setY(maxHeight + 0.05);
                reusableCheckLoc.setZ(playerLoc.getZ());
                reusableCheckLoc.setYaw(playerLoc.getYaw());
                reusableCheckLoc.setPitch(playerLoc.getPitch());
                player.teleport(reusableCheckLoc);
            }
        } else if (newY < minHeight) {
            newY = minHeight;
            // Same for physical floor limit
            if (playerLoc.getY() < minHeight + 0.05) {
                reusableCheckLoc.setWorld(playerLoc.getWorld());
                reusableCheckLoc.setX(playerLoc.getX());
                reusableCheckLoc.setY(minHeight + 0.05);
                reusableCheckLoc.setZ(playerLoc.getZ());
                reusableCheckLoc.setYaw(playerLoc.getYaw());
                reusableCheckLoc.setPitch(playerLoc.getPitch());
                player.teleport(reusableCheckLoc);
            }
        }

        carpetCenterLoc.setX(newX);
        carpetCenterLoc.setY(newY);
        carpetCenterLoc.setZ(newZ);

        // --- 🎭 PROCEDURAL VISUAL FX MATH ---
        ageTicks++;

        // 1. Cyclic Floating Routine (Bobbing)
        double bobOffset = Math.sin(ageTicks * 0.15) * 0.04;

        // 2. Dynamic Tilt Resolution (Banking)
        float currentYawVal = playerLoc.getYaw();
        float deltaYaw = currentYawVal - lastYaw;
        if (deltaYaw > 180)
            deltaYaw -= 360;
        if (deltaYaw < -180)
            deltaYaw += 360;

        float targetRoll = Math.max(-0.35f, Math.min(0.35f, deltaYaw * 0.06f));
        if (playerLoc.getWorld().hasStorm()) {
            targetRoll += (float) (Math.sin(ageTicks * 0.45) * 0.08);
        }
        currentRoll = currentRoll + (targetRoll - currentRoll) * 0.25f;
        lastYaw = currentYawVal;

        // --- ENGINE OPTIMIZATION: SMART POSITIONAL THROTTLING ---
        // visualLoc intentionally excludes bobOffset to suppress repetitive telemetry
        // packets!
        reusableVisualLoc.setWorld(carpetCenterLoc.getWorld());
        reusableVisualLoc.setX(carpetCenterLoc.getX());
        reusableVisualLoc.setY(carpetCenterLoc.getY() + this.verticalOffset);
        reusableVisualLoc.setZ(carpetCenterLoc.getZ());
        reusableVisualLoc.setYaw(currentYawVal);
        reusableVisualLoc.setPitch(0);

        // Calculate localized spatial deltas to avoid reduntant packet floods
        boolean needsTeleport = false;
        if (lastSentLoc.getWorld() == null || !reusableVisualLoc.getWorld().equals(lastSentLoc.getWorld())) {
            needsTeleport = true;
            this.isMoving = true;
        } else {
            double distSq = reusableVisualLoc.distanceSquared(lastSentLoc);
            float yawDiff = Math.abs(reusableVisualLoc.getYaw() - lastSentLoc.getYaw());
            // Register true movement state if delta distance or orientation threshold
            // exceeded
            this.isMoving = distSq > 0.0001;
            if (this.isMoving || yawDiff > 0.5f) {
                needsTeleport = true;
            }
        }

        // --- IDLE AUTO-DESPAWN SYSTEM ---
        if (this.idleDespawnSeconds > 0) {
            if (this.isMoving) {
                this.idleTicks = 0;
            } else {
                this.idleTicks++;
                if (this.idleTicks >= this.idleDespawnSeconds * 20) {
                    this.active = false;

                    org.bukkit.configuration.file.FileConfiguration msgConfig = MagicCarpet.getInstance()
                            .getMessagesConfig();
                    String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                    String msg = msgConfig.getString("idle-despawned",
                            "&c⚠ Your magic carpet dissolved due to inactivity!");
                    player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + msg));
                    return;
                }
            }
        }

        // --- Energy Drain System ---
        if (this.energyEnabled && this.energyBar != null && ageTicks % 20 == 0) {
            double drain = this.isMoving ? this.drainMoving : this.drainStationary;
            int batteryLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_BATTERY_LEVEL,
                    PersistentDataType.INTEGER, 1);
            drain = drain * (1.0 - (batteryLvl - 1) * 0.15);
            double nextEnergy = Math.max(0.0, this.currentEnergy - drain);
            fr.skynex.magiccarpet.api.events.CarpetEnergyChangeEvent drainEvent =
                    new fr.skynex.magiccarpet.api.events.CarpetEnergyChangeEvent(
                            player, fr.skynex.magiccarpet.api.events.CarpetEnergyChangeEvent.Cause.DRAIN, this.currentEnergy, nextEnergy);
            Bukkit.getPluginManager().callEvent(drainEvent);
            if (!drainEvent.isCancelled()) {
                this.currentEnergy = Math.max(0.0, Math.min(this.maxEnergy, drainEvent.getNewEnergy()));
            }

            if (this.currentEnergy <= 0.0) {
                this.active = false;
                player.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, 0.0);

                String soundStr = config != null ? config.energySoundDepleted : "ENTITY_ITEM_BREAK";
                org.bukkit.Sound parsedSound = MagicCarpet.getInstance().parseSound(soundStr);
                if (parsedSound != null) {
                    player.playSound(player.getLocation(), parsedSound, 1.0f, 0.8f);
                }

                org.bukkit.configuration.file.FileConfiguration msgConfig = MagicCarpet.getInstance()
                        .getMessagesConfig();
                String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                String msg = msgConfig.getString("energy-depleted", "&c⚠ Your carpet ran out of energy and dissolved!");
                player.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + msg));
                return;
            }

            int currentPercent = (int) this.currentEnergy;
            if (currentPercent != lastEnergyPercent) {
                lastEnergyPercent = currentPercent;
                String barTitle = config != null ? config.energyBossBarTitle : "&d&lMagic Carpet Energy: &f<energy>%";
                this.energyBar.setTitle(formatBossBarTitle(barTitle, this.currentEnergy));
                this.energyBar.setProgress(Math.max(0.0, Math.min(1.0, this.currentEnergy / this.maxEnergy)));
            }
        }

        // Execute intensive server teleport ONLY upon legitimate delta threshold
        // breach!
        if (needsTeleport) {
            displayEntity.teleport(reusableVisualLoc);

            lastSentLoc.setWorld(reusableVisualLoc.getWorld());
            lastSentLoc.setX(reusableVisualLoc.getX());
            lastSentLoc.setY(reusableVisualLoc.getY());
            lastSentLoc.setZ(reusableVisualLoc.getZ());
            lastSentLoc.setYaw(reusableVisualLoc.getYaw());
            lastSentLoc.setPitch(reusableVisualLoc.getPitch());
        }

        // Decrement Acrobatic Ticks
        if (boostTicksRemaining > 0) {
            boostTicksRemaining--;
            if (boostTicksRemaining == 0) {
                int motorLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL,
                        PersistentDataType.INTEGER, 1);
                float customSpeed = (config != null ? config.walkSpeed : 0.35f) + (motorLvl - 1) * 0.05f;
                player.setWalkSpeed(customSpeed);
            }
            player.getWorld().spawnParticle(Particle.DRAGON_BREATH, player.getLocation(), 2, 0.1, 0.1, 0.1, 0.01);
        }
        if (boostCooldownTicks > 0) {
            boostCooldownTicks--;
        }
        if (rollTicksRemaining > 0) {
            rollTicksRemaining--;
        }
        if (rollCooldownTicks > 0) {
            rollCooldownTicks--;
        }

        // --- CLIENT-SIDE BOBBING MATRIX INJECTION ---
        // Injecting offsets directly into the transformation matrix offloads animations
        // to GPU.
        // Server resource loading remains near-zero!
        float halfSize = this.size / 2.0f;
        Transformation currentTrans;

        float rollAngle = 0.0f;
        if (rollTicksRemaining > 0) {
            float progress = (15 - rollTicksRemaining) / 15.0f;
            rollAngle = progress * (float) (2.0 * Math.PI);
        }

        if (displayEntity instanceof BlockDisplay) {
            currentTrans = new Transformation(
                    reusableTranslation.set(-halfSize, (float) bobOffset, -halfSize),
                    reusableRotation.set(currentRoll + rollAngle, 0, 0, 1),
                    reusableScale.set(this.size, 0.05f, this.size),
                    reusableIdentityRotation);
        } else {
            currentTrans = new Transformation(
                    reusableTranslation.set(0.0f, (float) bobOffset, 0.0f),
                    reusableRotation.set(currentRoll + rollAngle, 0, 0, 1),
                    reusableScale.set(this.size, this.size, this.size),
                    reusableIdentityRotation);
        }
        displayEntity.setTransformation(currentTrans);
        displayEntity.setInterpolationDuration(1);

        // 3. Particle Generators (Throttle idle usage)
        // Stationary: 1 per 10 ticks. In motion: 1 per 2 ticks.
        int particleInterval = isMoving ? 2 : 10;

        if (ageTicks % particleInterval == 0) {
            double rad = Math.toRadians(playerLoc.getYaw());
            double cos = Math.cos(rad);
            double sin = Math.sin(rad);
            double offset = halfSize * 0.8;

            double cornerX = -(sin * offset) + (cos * offset);
            double cornerZ = (cos * offset) + (sin * offset);

            // Clone avoidance utilizing pre-allocated Location buffers
            reusablePartLoc1.setWorld(lastSentLoc.getWorld());
            reusablePartLoc1.setX(lastSentLoc.getX() - cornerX);
            reusablePartLoc1.setY(lastSentLoc.getY() + bobOffset);
            reusablePartLoc1.setZ(lastSentLoc.getZ() - cornerZ);

            reusablePartLoc2.setWorld(lastSentLoc.getWorld());
            reusablePartLoc2.setX(lastSentLoc.getX() + cornerX);
            reusablePartLoc2.setY(lastSentLoc.getY() + bobOffset);
            reusablePartLoc2.setZ(lastSentLoc.getZ() + cornerZ);

            reusablePartLoc1.getWorld().spawnParticle(this.currentParticle, reusablePartLoc1, 1, 0, 0, 0, 0.02);
            reusablePartLoc2.getWorld().spawnParticle(this.currentParticle, reusablePartLoc2, 1, 0, 0, 0, 0.02);

            if (lastSentLoc.getWorld().hasStorm()) {
                Particle weatherParticle = lastSentLoc.getWorld().isThundering() ? Particle.ELECTRIC_SPARK : Particle.FALLING_WATER;
                lastSentLoc.getWorld().spawnParticle(weatherParticle, lastSentLoc, 2, halfSize * 0.5, 0.1, halfSize * 0.5, 0.01);
            }
        }

        // --- Utility Upgrades (Light Aura, Magnet, Solar, Bag Visual, Follow) ---
        tickUtilityUpgrades(player, playerLoc);

        // Cycle the underlying collision grid state
        updatePhysicalBlocks();

        // --- Tandem Seating Update ---
        for (int i = 0; i < passengerUUIDs.size(); i++) {
            org.bukkit.entity.ArmorStand seat = passengerSeats.get(i);
            if (seat != null && seat.isValid()) {
                org.bukkit.util.Vector dir = playerLoc.getDirection();
                dir.setY(0);
                if (dir.lengthSquared() > 0) {
                    dir.normalize();
                }
                org.bukkit.util.Vector offset = dir.multiply(-(i + 1) * 0.9);
                reusableCheckLoc.setWorld(carpetCenterLoc.getWorld());
                reusableCheckLoc.setX(carpetCenterLoc.getX() + offset.getX());
                reusableCheckLoc.setY(carpetCenterLoc.getY() + offset.getY() + 0.1);
                reusableCheckLoc.setZ(carpetCenterLoc.getZ() + offset.getZ());
                reusableCheckLoc.setYaw(playerLoc.getYaw());
                reusableCheckLoc.setPitch(0);
                seat.teleport(reusableCheckLoc);

                UUID pUuid = passengerUUIDs.get(i);
                Player passenger = Bukkit.getPlayer(pUuid);
                if (passenger != null && passenger.isOnline() && passenger.getVehicle() == null) {
                    seat.addPassenger(passenger);
                }
            }
        }
    }

    private void updatePhysicalBlocks() {
        // Resolve centripetal block voxel direct below construct footprint
        int centerX = carpetCenterLoc.getBlockX();
        int centerZ = carpetCenterLoc.getBlockZ();
        int carpetY = (int) Math.floor(carpetCenterLoc.getY()) - 1; // Solid plane must reside beneath feet

        // CRITICAL OPTIMIZATION SENTINEL: Halt instantly if lingering in existing voxel
        if (centerX == lastBlockX && centerZ == lastBlockZ && carpetY == lastBlockY) {
            return;
        }

        // Refresh sentinel position
        this.lastBlockX = centerX;
        this.lastBlockY = carpetY;
        this.lastBlockZ = centerZ;

        desiredBlocks.clear();
        int radius = 1; // Builds 3x3 raster grid (offset -1 to +1)

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Block b = carpetCenterLoc.getWorld().getBlockAt(centerX + dx, carpetY, centerZ + dz);
                desiredBlocks.add(b);
            }
        }

        // 1. Purge obsolete blocks existing outside current sweep
        reusableObsoleteBlocks.clear();
        for (Block b : overriddenBlocks.keySet()) {
            if (!desiredBlocks.contains(b)) {
                reusableObsoleteBlocks.add(b);
            }
        }
        for (Block b : reusableObsoleteBlocks) {
            CarpetManager.releaseCarpetBlock(b, overriddenBlocks);
        }

        // 2. Materialize new collision anchors
        for (Block b : desiredBlocks) {
            CarpetManager.claimCarpetBlock(b, overriddenBlocks);
        }
    }

    private void restoreAllBlocks() {
        List<Block> keys = new ArrayList<>(overriddenBlocks.keySet());
        for (Block b : keys) {
            CarpetManager.releaseCarpetBlock(b, overriddenBlocks);
        }
        overriddenBlocks.clear();
    }

    public void remove() {
        active = false;

        // Revert to baseline movement capacity
        Player player = Bukkit.getPlayer(playerUUID);
        if (player != null) {
            if (player.isOnline()) {
                player.setWalkSpeed(originalWalkSpeed);
            }

            // Save final energy state to persistent storage
            if (this.energyEnabled) {
                player.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE,
                        this.currentEnergy);
            }
        }

        // Eject all passengers and remove their seats safely
        List<org.bukkit.entity.ArmorStand> seatsCopy = new ArrayList<>(passengerSeats);
        passengerSeats.clear();
        passengerUUIDs.clear();
        for (org.bukkit.entity.ArmorStand seat : seatsCopy) {
            if (seat != null && !seat.isDead()) {
                for (org.bukkit.entity.Entity pass : seat.getPassengers()) {
                    seat.removePassenger(pass);
                    if (pass instanceof Player) {
                        if (MagicCarpet.getInstance().getPlayerListener() != null) {
                            MagicCarpet.getInstance().getPlayerListener().addFallProtection(pass.getUniqueId());
                        }
                        org.bukkit.configuration.file.FileConfiguration msgConfig = MagicCarpet.getInstance()
                                .getMessagesConfig();
                        String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");
                        String msg = msgConfig.getString("pilot-left",
                                "&cThe pilot dissolved the carpet. You fell safely.");
                        pass.sendMessage(fr.skynex.magiccarpet.util.ColorUtils.parse(prefix + msg));
                    }
                }
                seat.remove();
            }
        }

        // Destroy active BossBar display cleanly
        if (this.energyBar != null) {
            this.energyBar.removeAll();
            this.energyBar = null;
        }

        if (displayEntity != null && displayEntity.isValid()) {
            displayEntity.remove();
        }
        if (bagDisplay != null && bagDisplay.isValid()) {
            bagDisplay.remove();
            bagDisplay = null;
        }
        if (lastLightBlock != null && lastLightBlock.getType() == Material.LIGHT) {
            lastLightBlock.setType(Material.AIR, false);
            lastLightBlock = null;
        }
        restoreAllBlocks();
    }

    public boolean isActive() {
        return active;
    }

    public double getCurrentEnergy() {
        return this.currentEnergy;
    }

    public void addEnergy(double amount) {
        if (!this.energyEnabled)
            return;
        double target = Math.max(0.0, Math.min(this.maxEnergy, this.currentEnergy + amount));
        Player p = Bukkit.getPlayer(playerUUID);
        if (p != null) {
            fr.skynex.magiccarpet.api.events.CarpetEnergyChangeEvent energyEvent = new fr.skynex.magiccarpet.api.events.CarpetEnergyChangeEvent(
                    p, fr.skynex.magiccarpet.api.events.CarpetEnergyChangeEvent.Cause.CHARGE, this.currentEnergy, target);
            Bukkit.getPluginManager().callEvent(energyEvent);
            if (energyEvent.isCancelled()) return;
            target = Math.max(0.0, Math.min(this.maxEnergy, energyEvent.getNewEnergy()));
        }
        this.currentEnergy = target;

        if (p != null) {
            p.getPersistentDataContainer().set(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, this.currentEnergy);

            if (this.energyBar != null) {
                fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
                String barTitle = config != null ? config.energyBossBarTitle : "&d&lMagic Carpet Energy: &f<energy>%";
                this.energyBar.setTitle(formatBossBarTitle(barTitle, this.currentEnergy));
                this.energyBar.setProgress(Math.max(0.0, Math.min(1.0, this.currentEnergy / this.maxEnergy)));
            }
        }
    }

    private String formatBossBarTitle(String barTitle, double currentEnergy) {
        if (barTitle == null)
            return "";
        return fr.skynex.magiccarpet.util.ColorUtils
                .toLegacy(barTitle.replace("<energy>", String.valueOf((int) currentEnergy)));
    }

    // --- Autopilot Handlers ---
    public boolean isAutopilotActive() {
        return autopilotActive;
    }

    public Location getCarpetLocation() {
        return carpetCenterLoc != null ? carpetCenterLoc.clone() : null;
    }

    public void startAutopilot(Location target) {
        Player p = Bukkit.getPlayer(playerUUID);
        if (p != null) {
            fr.skynex.magiccarpet.api.events.CarpetAutopilotEvent apEvent =
                    new fr.skynex.magiccarpet.api.events.CarpetAutopilotEvent(p, target);
            Bukkit.getPluginManager().callEvent(apEvent);
            if (apEvent.isCancelled()) return;
        }
        this.autopilotTarget = target;
        this.autopilotActive = true;
    }

    public void stopAutopilot() {
        this.autopilotTarget = null;
        this.autopilotActive = false;
    }

    public void startFollow(UUID targetUUID) {
        this.followTargetUUID = targetUUID;
        stopAutopilot();
    }

    public void stopFollow() {
        this.followTargetUUID = null;
    }

    public boolean isFollowing() {
        return followTargetUUID != null;
    }

    public void triggerHorn() {
        Player p = Bukkit.getPlayer(playerUUID);
        if (p == null || carpetCenterLoc == null) return;
        fr.skynex.magiccarpet.api.events.CarpetHornEvent hornEvent = new fr.skynex.magiccarpet.api.events.CarpetHornEvent(p);
        Bukkit.getPluginManager().callEvent(hornEvent);
        if (hornEvent.isCancelled()) return;
        carpetCenterLoc.getWorld().playSound(carpetCenterLoc, Sound.ITEM_GOAT_HORN_SOUND_0, 1.0f, 1.1f);
        for (int i = 0; i < 16; i++) {
            double angle = (2 * Math.PI * i) / 16.0;
            Location ringLoc = carpetCenterLoc.clone().add(Math.cos(angle) * 1.8, 0.3, Math.sin(angle) * 1.8);
            carpetCenterLoc.getWorld().spawnParticle(Particle.END_ROD, ringLoc, 1, 0, 0, 0, 0.05);
        }
    }

    private void spawnBagDisplay(Location loc) {
        if (bagDisplay != null && bagDisplay.isValid()) bagDisplay.remove();
        bagDisplay = (BlockDisplay) loc.getWorld().spawnEntity(loc, EntityType.BLOCK_DISPLAY);
        bagDisplay.setBlock(Bukkit.createBlockData(Material.CHEST));
        bagDisplay.setTeleportDuration(1);
        bagDisplay.setTransformation(new Transformation(
                new Vector3f(-0.22f, 0.05f, -0.22f),
                new AxisAngle4f(0, 0, 0, 1),
                new Vector3f(0.45f, 0.45f, 0.45f),
                new AxisAngle4f(0, 0, 0, 1)));
    }

    private void tickUtilityUpgrades(Player player, Location playerLoc) {
        if (bagDisplay != null && bagDisplay.isValid() && lastSentLoc.getWorld() != null) {
            org.bukkit.util.Vector back = playerLoc.getDirection().setY(0);
            if (back.lengthSquared() > 0) back.normalize().multiply(-0.85);
            Location bagLoc = lastSentLoc.clone().add(back);
            bagLoc.setYaw(playerLoc.getYaw());
            bagLoc.setPitch(0);
            bagDisplay.teleport(bagLoc);
        }

        if (ageTicks % 4 == 0) {
            int lightLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_LIGHT_LEVEL, PersistentDataType.INTEGER, 0);
            if (lightLvl > 0) {
                Block eyeBlock = player.getEyeLocation().getBlock();
                if (eyeBlock.getType() == Material.AIR) {
                    if (lastLightBlock != null && !lastLightBlock.equals(eyeBlock) && lastLightBlock.getType() == Material.LIGHT) {
                        lastLightBlock.setType(Material.AIR, false);
                    }
                    eyeBlock.setType(Material.LIGHT, false);
                    lastLightBlock = eyeBlock;
                }
            }

            int magnetLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MAGNET_LEVEL, PersistentDataType.INTEGER, 0);
            if (magnetLvl > 0) {
                double radius = magnetLvl >= 2 ? 5.5 : 3.5;
                for (org.bukkit.entity.Entity ent : player.getNearbyEntities(radius, radius, radius)) {
                    if (ent instanceof org.bukkit.entity.Item || ent instanceof org.bukkit.entity.ExperienceOrb) {
                        org.bukkit.util.Vector pull = playerLoc.toVector().subtract(ent.getLocation().toVector());
                        if (pull.lengthSquared() > 0.05) {
                            ent.setVelocity(pull.normalize().multiply(0.45));
                        }
                    }
                }
            }
        }

        if (ageTicks % 20 == 0 && energyEnabled) {
            int solarLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_SOLAR_LEVEL, PersistentDataType.INTEGER, 0);
            if (solarLvl > 0 && playerLoc.getWorld().getTime() < 12500 && !playerLoc.getWorld().hasStorm()
                    && playerLoc.getBlock().getLightFromSky() >= 12) {
                addEnergy(0.5 * solarLvl);
            }
        }

        if (followTargetUUID != null) {
            Player leader = Bukkit.getPlayer(followTargetUUID);
            CarpetSession leaderSession = leader != null ? MagicCarpet.getInstance().getCarpetManager().getSession(followTargetUUID) : null;
            if (leader == null || !leader.isOnline() || leaderSession == null || !leaderSession.isActive()
                    || !leader.getWorld().equals(player.getWorld())) {
                stopFollow();
            } else {
                org.bukkit.util.Vector dir = leader.getLocation().getDirection().setY(0);
                if (dir.lengthSquared() > 0) dir.normalize();
                org.bukkit.util.Vector right = new org.bukkit.util.Vector(-dir.getZ(), 0, dir.getX()).multiply(2.2);
                Location desired = leader.getLocation().add(right).subtract(dir.clone().multiply(0.8));
                org.bukkit.util.Vector move = desired.toVector().subtract(playerLoc.toVector());
                if (move.lengthSquared() > 1.0) {
                    Location next = playerLoc.clone().add(move.normalize().multiply(0.35));
                    next.setYaw(leader.getLocation().getYaw());
                    next.setPitch(playerLoc.getPitch());
                    player.teleport(next);
                }
            }
        }
    }

    // --- Tandem Seating Handlers ---
    public List<UUID> getPassengerUUIDs() {
        return passengerUUIDs;
    }

    public boolean addPassenger(Player passenger) {
        Player pilot = Bukkit.getPlayer(playerUUID);
        if (pilot == null)
            return false;
        int cabinLvl = pilot.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_CABIN_LEVEL,
                PersistentDataType.INTEGER, 1);
        if (passengerUUIDs.size() >= cabinLvl - 1) {
            return false;
        }
        fr.skynex.magiccarpet.api.events.CarpetPassengerEvent passEvent = new fr.skynex.magiccarpet.api.events.CarpetPassengerEvent(
                pilot, passenger, fr.skynex.magiccarpet.api.events.CarpetPassengerEvent.Action.JOIN);
        Bukkit.getPluginManager().callEvent(passEvent);
        if (passEvent.isCancelled()) {
            return false;
        }

        // Spawn invisible ArmorStand
        Location seatLoc = carpetCenterLoc.clone().add(0, 0.1, 0);
        org.bukkit.entity.ArmorStand seat = (org.bukkit.entity.ArmorStand) seatLoc.getWorld().spawnEntity(seatLoc,
                EntityType.ARMOR_STAND);
        seat.setVisible(false);
        seat.setGravity(false);
        seat.setMarker(true);
        seat.setBasePlate(false);
        seat.addPassenger(passenger);

        passengerUUIDs.add(passenger.getUniqueId());
        passengerSeats.add(seat);
        return true;
    }

    public void removePassenger(UUID uuid) {
        int idx = passengerUUIDs.indexOf(uuid);
        if (idx != -1) {
            Player pilot = Bukkit.getPlayer(playerUUID);
            Player p = Bukkit.getPlayer(uuid);
            if (pilot != null && p != null) {
                Bukkit.getPluginManager().callEvent(new fr.skynex.magiccarpet.api.events.CarpetPassengerEvent(
                        pilot, p, fr.skynex.magiccarpet.api.events.CarpetPassengerEvent.Action.EJECT));
            }
            passengerUUIDs.remove(idx);
            org.bukkit.entity.ArmorStand seat = (idx < passengerSeats.size()) ? passengerSeats.remove(idx) : null;
            if (seat != null) {
                if (p != null) {
                    seat.removePassenger(p);
                    if (MagicCarpet.getInstance().getPlayerListener() != null) {
                        MagicCarpet.getInstance().getPlayerListener().addFallProtection(uuid);
                    }
                }
                if (!seat.isDead()) {
                    seat.remove();
                }
            }
        }
    }

    public void refreshSpeed(Player player) {
        if (player == null) return;
        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
        int motorLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL, PersistentDataType.INTEGER, 1);
        float speedBonus = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_SPEED_BONUS, PersistentDataType.FLOAT, 0.0f);
        float mult = fr.skynex.magiccarpet.api.MagicCarpetProvider.isReady()
                ? fr.skynex.magiccarpet.api.MagicCarpetProvider.get().getSpeedMultiplier(player) : 1.0f;
        float speed = ((config != null ? config.walkSpeed : 0.35f) + (motorLvl - 1) * 0.05f + speedBonus) * mult;
        player.setWalkSpeed(Math.max(0.05f, Math.min(1.0f, speed)));
    }

    // --- Acrobatics Handlers ---
    public boolean triggerBoost() {
        if (boostCooldownTicks > 0)
            return false;
        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null)
            return false;
        fr.skynex.magiccarpet.api.events.CarpetBoostEvent boostEvent = new fr.skynex.magiccarpet.api.events.CarpetBoostEvent(player);
        Bukkit.getPluginManager().callEvent(boostEvent);
        if (boostEvent.isCancelled())
            return false;

        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
        double cost = config != null ? config.acrobaticsBoostEnergyCost : 20.0;

        if (this.energyEnabled) {
            if (this.currentEnergy < cost) {
                return false;
            }
            this.currentEnergy -= cost;
        }

        double duration = config != null ? config.acrobaticsBoostDurationSeconds : 3.0;
        double cooldown = config != null ? config.acrobaticsBoostCooldownSeconds : 10.0;

        this.boostTicksRemaining = (int) (duration * 20);
        this.boostCooldownTicks = (int) (cooldown * 20);

        int motorLvl = player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL,
                PersistentDataType.INTEGER, 1);
        float baseSpeed = (config != null ? config.walkSpeed : 0.35f) + (motorLvl - 1) * 0.05f;
        float boostSpeed = baseSpeed + (config != null ? (float) config.acrobaticsBoostSpeedIncrease : 0.3f);
        player.setWalkSpeed(boostSpeed);

        player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_SHOOT, 1.0f, 1.2f);
        return true;
    }

    public boolean triggerRoll() {
        if (rollCooldownTicks > 0)
            return false;
        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null)
            return false;
        fr.skynex.magiccarpet.api.events.CarpetRollEvent rollEvent = new fr.skynex.magiccarpet.api.events.CarpetRollEvent(player);
        Bukkit.getPluginManager().callEvent(rollEvent);
        if (rollEvent.isCancelled())
            return false;

        fr.skynex.magiccarpet.CarpetConfig config = MagicCarpet.getInstance().getCarpetConfig();
        double cooldown = config != null ? config.acrobaticsRollCooldownSeconds : 5.0;

        this.rollTicksRemaining = 15;
        this.rollCooldownTicks = (int) (cooldown * 20);

        player.playSound(player.getLocation(), Sound.ENTITY_WIND_CHARGE_THROW, 1.0f, 1.5f);
        return true;
    }
}
