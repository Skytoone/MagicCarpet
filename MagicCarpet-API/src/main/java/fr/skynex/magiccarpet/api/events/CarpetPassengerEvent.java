package fr.skynex.magiccarpet.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetPassengerEvent extends CarpetEvent implements Cancellable {

    public enum Action {
        JOIN, EJECT
    }

    private final Player passenger;
    private final Action action;
    private boolean cancelled = false;

    public CarpetPassengerEvent(Player pilot, Player passenger, Action action) {
        super(pilot);
        this.passenger = passenger;
        this.action = action;
    }

    public Player getPassenger() { return passenger; }
    public Action getAction() { return action; }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
