package fr.skynex.magiccarpet.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetRaceStartEvent extends CarpetEvent implements Cancellable {

    private final String trackName;
    private boolean cancelled = false;

    public CarpetRaceStartEvent(Player player, String trackName) {
        super(player);
        this.trackName = trackName;
    }

    public String getTrackName() {
        return trackName;
    }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
