package fr.skynex.magiccarpet.api.hook;

import org.bukkit.Location;
import org.bukkit.entity.Player;

@FunctionalInterface
public interface FlightCondition {
    boolean canFly(Player player, Location location);
}
