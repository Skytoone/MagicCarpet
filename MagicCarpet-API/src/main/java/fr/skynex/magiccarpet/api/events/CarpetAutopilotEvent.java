package fr.skynex.magiccarpet.api.events;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetAutopilotEvent extends CarpetEvent implements Cancellable {

    private final Location target;
    private boolean cancelled = false;

    public CarpetAutopilotEvent(Player player, Location target) {
        super(player);
        this.target = target;
    }

    public Location getTarget() {
        return target;
    }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
