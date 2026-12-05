package fr.skynex.magiccarpet.api.events;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetUnparkEvent extends CarpetEvent implements Cancellable {

    private final Location location;
    private boolean cancelled = false;

    public CarpetUnparkEvent(Player player, Location location) {
        super(player);
        this.location = location;
    }

    public Location getLocation() { return location; }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
