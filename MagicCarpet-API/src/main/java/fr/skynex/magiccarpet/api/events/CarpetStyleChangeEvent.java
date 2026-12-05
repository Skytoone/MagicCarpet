package fr.skynex.magiccarpet.api.events;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetStyleChangeEvent extends CarpetEvent implements Cancellable {

    private final Material material;
    private final String customItemId;
    private boolean cancelled = false;

    public CarpetStyleChangeEvent(Player player, Material material, String customItemId) {
        super(player);
        this.material = material;
        this.customItemId = customItemId;
    }

    public Material getMaterial() { return material; }
    public String getCustomItemId() { return customItemId; }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
