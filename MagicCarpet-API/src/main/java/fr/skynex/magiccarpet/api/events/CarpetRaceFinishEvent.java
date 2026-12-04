package fr.skynex.magiccarpet.api.events;

import org.bukkit.entity.Player;

public class CarpetRaceFinishEvent extends CarpetEvent {

    private final String trackName;
    private final long elapsedMs;

    public CarpetRaceFinishEvent(Player player, String trackName, long elapsedMs) {
        super(player);
        this.trackName = trackName;
        this.elapsedMs = elapsedMs;
    }

    public String getTrackName() {
        return trackName;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }
}
