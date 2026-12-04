package fr.skynex.magiccarpet.api.events;

import org.bukkit.entity.Player;

public class CarpetDismissEvent extends CarpetEvent {

    public CarpetDismissEvent(Player player) {
        super(player);
    }
}
