package fr.skynex.magiccarpet.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetEnergyChangeEvent extends CarpetEvent implements Cancellable {

    public enum Cause {
        DRAIN, CHARGE, SOLAR, API
    }

    private final Cause cause;
    private final double oldEnergy;
    private double newEnergy;
    private boolean cancelled = false;

    public CarpetEnergyChangeEvent(Player player, Cause cause, double oldEnergy, double newEnergy) {
        super(player);
        this.cause = cause;
        this.oldEnergy = oldEnergy;
        this.newEnergy = newEnergy;
    }

    public Cause getCause() { return cause; }
    public double getOldEnergy() { return oldEnergy; }
    public double getNewEnergy() { return newEnergy; }
    public void setNewEnergy(double newEnergy) { this.newEnergy = Math.max(0.0, newEnergy); }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
