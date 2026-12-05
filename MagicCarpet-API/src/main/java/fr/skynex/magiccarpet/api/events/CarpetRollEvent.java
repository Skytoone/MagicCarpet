package fr.skynex.magiccarpet.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetRollEvent extends CarpetEvent implements Cancellable {

    private boolean cancelled = false;

    public CarpetRollEvent(Player player) {
        super(player);
    }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
