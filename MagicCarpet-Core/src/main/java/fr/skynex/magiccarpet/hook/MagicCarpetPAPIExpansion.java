package fr.skynex.magiccarpet.hook;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.carpet.CarpetSession;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MagicCarpetPAPIExpansion extends PlaceholderExpansion {

    private final MagicCarpet plugin;

    public MagicCarpetPAPIExpansion(MagicCarpet plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() { return "magiccarpet"; }

    @Override
    public @NotNull String getAuthor() { return "Skynex"; }

    @Override
    public @NotNull String getVersion() { return plugin.getPluginMeta().getVersion(); }

    @Override
    public boolean persist() { return true; }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";
        CarpetSession session = plugin.getCarpetManager().getSession(player.getUniqueId());
        return switch (params.toLowerCase()) {
            case "active" -> (session != null && session.isActive()) ? "true" : "false";
            case "energy" -> {
                double e = session != null ? session.getCurrentEnergy()
                        : player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_ENERGY, PersistentDataType.DOUBLE, 100.0);
                yield String.valueOf((int) Math.round(e));
            }
            case "speed" -> String.format("%.2f", player.getWalkSpeed());
            case "style" -> {
                String customId = player.getPersistentDataContainer().get(MagicCarpet.KEY_CUSTOM_ITEM_ID, PersistentDataType.STRING);
                if (customId != null && !customId.isEmpty()) yield customId;
                Material mat = plugin.getCarpetManager().getPlayerPreferredMaterial(player.getUniqueId());
                yield mat != null ? mat.name() : (plugin.getCarpetConfig() != null ? plugin.getCarpetConfig().defaultMaterial : "BLUE_STAINED_GLASS");
            }
            case "motor_level" -> String.valueOf(player.getPersistentDataContainer().getOrDefault(MagicCarpet.KEY_MOTOR_LEVEL, PersistentDataType.INTEGER, 1));
            case "autopilot" -> (session != null && session.isAutopilotActive()) ? "true" : "false";
            default -> null;
        };
    }
}
