package fr.skynex.magiccarpet.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

public class CarpetUpgradeEvent extends CarpetEvent implements Cancellable {

    public enum UpgradeType {
        MOTOR, BATTERY, EXHAUST, CABIN, BAG, LIGHT, MAGNET, SOLAR
    }

    private final UpgradeType upgradeType;
    private final int oldLevel;
    private final int newLevel;
    private double cost;
    private boolean cancelled = false;

    public CarpetUpgradeEvent(Player player, UpgradeType upgradeType, int oldLevel, int newLevel, double cost) {
        super(player);
        this.upgradeType = upgradeType;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
        this.cost = cost;
    }

    public UpgradeType getUpgradeType() { return upgradeType; }
    public int getOldLevel() { return oldLevel; }
    public int getNewLevel() { return newLevel; }
    public double getCost() { return cost; }
    public void setCost(double cost) { this.cost = Math.max(0.0, cost); }

    @Override
    public boolean isCancelled() { return cancelled; }

    @Override
    public void setCancelled(boolean cancel) { this.cancelled = cancel; }
}
