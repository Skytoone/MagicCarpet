package fr.skynex.magiccarpet.command;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.util.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class CarpetCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        FileConfiguration msgConfig = MagicCarpet.getInstance().getMessagesConfig();
        String prefix = msgConfig.getString("prefix", "&8[&bMagicCarpet&8] ");

        if (args.length > 0) {
            String sub = args[0].toLowerCase();
            switch (sub) {
                case "reload": {
                    if (!sender.hasPermission("magiccarpet.reload")) {
                        String raw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        sender.sendMessage(ColorUtils.parse(prefix + raw));
                        return true;
                    }
                    MagicCarpet.getInstance().reloadAll();
                    String rawConfig = msgConfig.getString("config-reloaded", "&aLa configuration a été rechargée !");
                    sender.sendMessage(ColorUtils.parse(prefix + rawConfig));
                    return true;
                }

                case "offall": {
                    if (!sender.hasPermission("magiccarpet.admin.offall")) {
                        String raw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        sender.sendMessage(ColorUtils.parse(prefix + raw));
                        return true;
                    }
                    MagicCarpet.getInstance().getCarpetManager().cleanup();
                    String rawAll = msgConfig.getString("carpet-cleared-all", "&c⚠️ Tous les tapis magiques du serveur ont été désactivés !");
                    Bukkit.broadcast(ColorUtils.parse(prefix + rawAll), "magiccarpet.admin");
                    sender.sendMessage(ColorUtils.parse(prefix + "&aAction confirmée : cleanup global effectué."));
                    return true;
                }

                case "park": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.park")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    boolean success = MagicCarpet.getInstance().getParkedCarpetManager().parkCarpet(player);
                    if (success) {
                        player.sendMessage(ColorUtils.parse(prefix + "&a✅ Votre tapis magique a été exposé avec succès !"));
                        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
                    } else {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique pour pouvoir l'exposer !"));
                    }
                    return true;
                }

                case "unpark":
                case "recover": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.park")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.ParkedCarpet pc = MagicCarpet.getInstance().getParkedCarpetManager().getParkedCarpetNear(player.getLocation(), 4.0);
                    if (pc == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cAucun tapis exposé ne se trouve près de vous (max 4 blocs) !"));
                        return true;
                    }
                    boolean success = MagicCarpet.getInstance().getParkedCarpetManager().unparkCarpet(player, pc);
                    if (success) {
                        player.sendMessage(ColorUtils.parse(prefix + "&a✅ Vous avez récupéré votre tapis magique !"));
                        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.0f);
                    } else {
                        player.sendMessage(ColorUtils.parse(prefix + "&cCe tapis magique ne vous appartient pas !"));
                    }
                    return true;
                }

                case "workshop":
                case "forge": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.workshop")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    MagicCarpet.getInstance().getWorkshopGUI().open(player);
                    return true;
                }

                case "set": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.use")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    MagicCarpet.getInstance().getCarpetGUI().open(player);
                    return true;
                }

                case "autopilot": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.autopilot")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    if (args.length < 2) {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("autopilot-invalid-coords", "&cInvalid coordinates! Use: /mc autopilot <x> <y> <z>")));
                        return true;
                    }
                    String arg1 = args[1].toLowerCase();
                    if (arg1.equals("stop")) {
                        session.stopAutopilot();
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("autopilot-stopped", "&cAutopilot stopped.")));
                        return true;
                    } else if (arg1.equals("to")) {
                        if (args.length < 3) {
                            player.sendMessage(ColorUtils.parse(prefix + "&cIndiquez le nom d'un joueur !"));
                            return true;
                        }
                        Player target = Bukkit.getPlayer(args[2]);
                        if (target == null || !target.isOnline()) {
                            player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("player-not-found", "&cThat player is not found or offline!")));
                            return true;
                        }
                        if (!target.getWorld().equals(player.getWorld())) {
                            player.sendMessage(ColorUtils.parse(prefix + "&cCe joueur n'est pas dans le même monde !"));
                            return true;
                        }
                        session.startAutopilot(target.getLocation());
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("autopilot-started", "&aAutopilot started!").replace("%target%", target.getName())));
                        return true;
                    } else {
                        if (args.length < 4) {
                            player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("autopilot-invalid-coords", "&cInvalid coordinates! Use: /mc autopilot <x> <y> <z>")));
                            return true;
                        }
                        try {
                            double x = Double.parseDouble(args[1]);
                            double y = Double.parseDouble(args[2]);
                            double z = Double.parseDouble(args[3]);
                            org.bukkit.Location loc = new org.bukkit.Location(player.getWorld(), x, y, z);
                            session.startAutopilot(loc);
                            player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("autopilot-started", "&aAutopilot started!").replace("%target%", x + ", " + y + ", " + z)));
                        } catch (NumberFormatException e) {
                            player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("autopilot-invalid-coords", "&cInvalid coordinates! Use: /mc autopilot <x> <y> <z>")));
                        }
                        return true;
                    }
                }

                case "roll": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.roll")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    if (session.triggerRoll()) {
                        // success
                    } else {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("roll-cooldown", "&cWait before doing another barrel roll!")));
                    }
                    return true;
                }

                case "boost": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.boost")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    if (session.triggerBoost()) {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("boost-activated", "&d⚡ Boost activated! Velocity increased.")));
                    } else {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("boost-cooldown", "&cBoost is still on cooldown / insufficient energy.")));
                    }
                    return true;
                }

                case "invite": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.invite")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    if (args.length < 2) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cUsage: /mc invite <player>"));
                        return true;
                    }
                    Player target = Bukkit.getPlayer(args[1]);
                    if (target == null || !target.isOnline()) {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("player-not-found", "&cThat player is not found or offline!")));
                        return true;
                    }
                    if (target.equals(player)) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous ne pouvez pas vous inviter vous-même !"));
                        return true;
                    }
                    MagicCarpet.getInstance().getCarpetManager().getPendingInvites().put(target.getUniqueId(), player.getUniqueId());
                    player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("invite-sent", "&aInvitation sent to &b%player%&a.").replace("%player%", target.getName())));
                    target.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("invite-received", "&e%player% &7invites you onto their magic carpet!").replace("%player%", player.getName())));
                    return true;
                }

                case "accept": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.invite")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    if (args.length < 2) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cUsage: /mc accept <player>"));
                        return true;
                    }
                    Player pilot = Bukkit.getPlayer(args[1]);
                    if (pilot == null || !pilot.isOnline()) {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("player-not-found", "&cThat player is not found or offline!")));
                        return true;
                    }
                    if (!player.getWorld().equals(pilot.getWorld())) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez être dans le même monde que le pilote !"));
                        return true;
                    }
                    if (player.getLocation().distanceSquared(pilot.getLocation()) > 2500) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous êtes trop loin du pilote pour monter sur son tapis ! (max 50 blocs)"));
                        return true;
                    }
                    UUID expectedPilotUuid = MagicCarpet.getInstance().getCarpetManager().getPendingInvites().get(player.getUniqueId());
                    if (expectedPilotUuid == null || !expectedPilotUuid.equals(pilot.getUniqueId())) {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("not-invited", "&cYou do not have a pending invitation from this player.")));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(pilot.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cLe tapis de ce joueur n'est plus actif !"));
                        return true;
                    }
                    if (session.addPassenger(player)) {
                        MagicCarpet.getInstance().getCarpetManager().getPendingInvites().remove(player.getUniqueId());
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("invite-accepted", "&aYou have joined &b%player%&a's carpet!").replace("%player%", pilot.getName())));
                        pilot.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("passenger-joined", "&b%player% &ajoined your carpet!").replace("%player%", player.getName())));
                    } else {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("cabin-full", "&cYour cabin is full! Upgrade it in the workshop.")));
                    }
                    return true;
                }

                case "eject": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.invite")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    if (args.length < 2) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cUsage: /mc eject <player>"));
                        return true;
                    }
                    Player target = Bukkit.getPlayer(args[1]);
                    if (target == null || !target.isOnline()) {
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("player-not-found", "&cThat player is not found or offline!")));
                        return true;
                    }
                    if (session.getPassengerUUIDs().contains(target.getUniqueId())) {
                        session.removePassenger(target.getUniqueId());
                        player.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("ejected-passenger", "&cYou ejected &b%player% &cfrom your carpet.").replace("%player%", target.getName())));
                        target.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("passenger-ejected", "&cYou were ejected from the carpet.")));
                    } else {
                        player.sendMessage(ColorUtils.parse(prefix + "&cCe joueur n'est pas passager sur votre tapis !"));
                    }
                    return true;
                }

                case "ejectall": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.invite")) {
                        String permRaw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                        player.sendMessage(ColorUtils.parse(prefix + permRaw));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    List<UUID> passengers = new ArrayList<>(session.getPassengerUUIDs());
                    for (UUID pUuid : passengers) {
                        session.removePassenger(pUuid);
                        Player target = Bukkit.getPlayer(pUuid);
                        if (target != null && target.isOnline()) {
                            target.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("passenger-ejected", "&cYou were ejected from the carpet.")));
                        }
                    }
                    player.sendMessage(ColorUtils.parse(prefix + "&aTous les passagers ont été éjectés."));
                    return true;
                }

                case "bag": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.bag")) {
                        sender.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.")));
                        return true;
                    }
                    MagicCarpet.getInstance().getCarpetBagGUI().open(player);
                    return true;
                }

                case "horn": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.horn")) {
                        sender.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.")));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    session.triggerHorn();
                    return true;
                }

                case "follow": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.follow")) {
                        sender.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.")));
                        return true;
                    }
                    fr.skynex.magiccarpet.carpet.CarpetSession session = MagicCarpet.getInstance().getCarpetManager().getSession(player.getUniqueId());
                    if (session == null) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cVous devez d'abord invoquer votre tapis magique !"));
                        return true;
                    }
                    if (args.length < 2 || args[1].equalsIgnoreCase("stop")) {
                        session.stopFollow();
                        player.sendMessage(ColorUtils.parse(prefix + "&eVol en formation arrêté."));
                        return true;
                    }
                    Player target = Bukkit.getPlayer(args[1]);
                    if (target == null || target.equals(player)) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cJoueur introuvable."));
                        return true;
                    }
                    session.startFollow(target.getUniqueId());
                    player.sendMessage(ColorUtils.parse(prefix + "&aVol en formation activé derrière &e" + target.getName() + "&a !"));
                    return true;
                }

                case "race": {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cCette commande est réservée aux joueurs."));
                        return true;
                    }
                    if (!player.hasPermission("magiccarpet.race")) {
                        sender.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.")));
                        return true;
                    }
                    fr.skynex.magiccarpet.race.RaceManager rm = MagicCarpet.getInstance().getRaceManager();
                    if (args.length < 2) {
                        player.sendMessage(ColorUtils.parse(prefix + "&eUsage: /mc race <create|addring|start|stop|top|delete> <nom>"));
                        return true;
                    }
                    String action = args[1].toLowerCase();
                    if (action.equals("stop")) {
                        rm.stopRace(player, true);
                        return true;
                    }
                    if (args.length < 3) {
                        player.sendMessage(ColorUtils.parse(prefix + "&cSpécifiez le nom du circuit."));
                        return true;
                    }
                    String trackName = args[2];
                    switch (action) {
                        case "create" -> {
                            if (!player.hasPermission("magiccarpet.race.admin")) {
                                player.sendMessage(ColorUtils.parse(prefix + "&cPermission manquante."));
                                return true;
                            }
                            player.sendMessage(ColorUtils.parse(prefix + (rm.createTrack(trackName) ? "&aCircuit &e" + trackName + " &acréé !" : "&cCe circuit existe déjà.")));
                        }
                        case "delete" -> {
                            if (!player.hasPermission("magiccarpet.race.admin")) {
                                player.sendMessage(ColorUtils.parse(prefix + "&cPermission manquante."));
                                return true;
                            }
                            player.sendMessage(ColorUtils.parse(prefix + (rm.deleteTrack(trackName) ? "&eCircuit supprimé." : "&cCircuit introuvable.")));
                        }
                        case "addring" -> {
                            if (!player.hasPermission("magiccarpet.race.admin")) {
                                player.sendMessage(ColorUtils.parse(prefix + "&cPermission manquante."));
                                return true;
                            }
                            player.sendMessage(ColorUtils.parse(prefix + (rm.addRing(trackName, player.getLocation()) ? "&aAnneau ajouté au circuit &e" + trackName + " &a!" : "&cCircuit introuvable.")));
                        }
                        case "start" -> {
                            if (!rm.startRace(player, trackName)) {
                                player.sendMessage(ColorUtils.parse(prefix + "&cCircuit introuvable ou sans anneaux."));
                            }
                        }
                        case "top" -> {
                            fr.skynex.magiccarpet.race.RaceManager.RaceTrack track = rm.getTrack(trackName);
                            if (track == null) {
                                player.sendMessage(ColorUtils.parse(prefix + "&cCircuit introuvable."));
                                return true;
                            }
                            player.sendMessage(ColorUtils.parse("&6&l🏆 Top - " + track.name));
                            track.bestTimes.entrySet().stream()
                                    .sorted(java.util.Map.Entry.comparingByValue())
                                    .limit(5)
                                    .forEach(e -> player.sendMessage(ColorUtils.parse("&7- &e" + e.getKey() + "&7: &b" + String.format("%.2fs", e.getValue() / 1000.0))));
                        }
                        default -> player.sendMessage(ColorUtils.parse(prefix + "&eUsage: /mc race <create|addring|start|stop|top|delete> <nom>"));
                    }
                    return true;
                }

                case "giveitem": {
                    if (!sender.hasPermission("magiccarpet.admin.giveitem")) {
                        sender.sendMessage(ColorUtils.parse(prefix + msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.")));
                        return true;
                    }
                    if (args.length < 2) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&eUsage: /mc giveitem <joueur> [material] [speedBonus]"));
                        return true;
                    }
                    Player target = Bukkit.getPlayer(args[1]);
                    if (target == null) {
                        sender.sendMessage(ColorUtils.parse(prefix + "&cJoueur introuvable."));
                        return true;
                    }
                    org.bukkit.Material mat = org.bukkit.Material.CYAN_STAINED_GLASS;
                    if (args.length >= 3) {
                        org.bukkit.Material m = org.bukkit.Material.getMaterial(args[2].toUpperCase());
                        if (m != null) mat = m;
                    }
                    float bonus = 0.05f;
                    if (args.length >= 4) {
                        try { bonus = Float.parseFloat(args[3]); } catch (NumberFormatException ignored) {}
                    }
                    target.getInventory().addItem(MagicCarpet.getInstance().getCarpetItemManager().createRolledCarpet(mat, bonus, "&b&lTapis Magique Enroulé"));
                    sender.sendMessage(ColorUtils.parse(prefix + "&aTapis enroulé donné à &e" + target.getName() + "&a."));
                    return true;
                }

                default: {
                    // Treat as player name
                    Player target = Bukkit.getPlayer(args[0]);
                    if (target != null) {
                        if (!sender.hasPermission("magiccarpet.admin.others")) {
                            String raw = msgConfig.getString("no-permission", "&cTu n'as pas la permission de faire cela.");
                            sender.sendMessage(ColorUtils.parse(prefix + raw));
                            return true;
                        }
                        
                        // Toggle target carpet
                        MagicCarpet.getInstance().getCarpetManager().toggleCarpet(target);
                        
                        // Dispatch notifications
                        String targetRaw = msgConfig.getString("toggled-by-admin", "&6[Admin] &eVotre tapis magique a été modifié par un administrateur.");
                        target.sendMessage(ColorUtils.parse(prefix + targetRaw));
                        
                        String senderRaw = msgConfig.getString("admin-toggled-other", "&aAction effectuée sur le tapis de &2%player%&a.")
                                .replace("%player%", target.getName());
                        sender.sendMessage(ColorUtils.parse(prefix + senderRaw));
                        return true;
                    }
                    
                    String rawNotFound = msgConfig.getString("player-not-found", "&cCe joueur est introuvable ou hors-ligne !");
                    sender.sendMessage(ColorUtils.parse(prefix + rawNotFound));
                    return true;
                }
            }
        }

        // Toggle command requires a physical player sender
        if (!(sender instanceof Player player)) {
            String raw = msgConfig.getString("player-only", "&cCette commande est réservée aux joueurs.");
            sender.sendMessage(ColorUtils.parse(prefix + raw));
            return true;
        }

        MagicCarpet.getInstance().getCarpetManager().toggleCarpet(player);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            completions.add("set");
            completions.add("park");
            completions.add("unpark");
            completions.add("workshop");
            completions.add("autopilot");
            completions.add("roll");
            completions.add("boost");
            completions.add("invite");
            completions.add("accept");
            completions.add("eject");
            completions.add("ejectall");
            completions.add("bag");
            completions.add("horn");
            completions.add("follow");
            completions.add("race");
            if (sender.hasPermission("magiccarpet.admin.giveitem")) {
                completions.add("giveitem");
            }
            
            // Administrator suggestion lists
            if (sender.hasPermission("magiccarpet.reload")) {
                completions.add("reload");
            }
            if (sender.hasPermission("magiccarpet.admin.offall")) {
                completions.add("offall");
            }
            
            // If user can toggle others, populate list with online usernames
            if (sender.hasPermission("magiccarpet.admin.others")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    completions.add(p.getName());
                }
            }

            // Filter output according to existing prefix string
            return completions.stream()
                    .filter(c -> c.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("autopilot")) {
            List<String> sub = new ArrayList<>();
            sub.add("stop");
            sub.add("to");
            return sub.stream()
                    .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("autopilot") && args[1].equalsIgnoreCase("to")) {
            List<String> players = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                players.add(p.getName());
            }
            return players.stream()
                    .filter(p -> p.toLowerCase().startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("invite") || args[0].equalsIgnoreCase("accept") || args[0].equalsIgnoreCase("eject") || args[0].equalsIgnoreCase("follow") || args[0].equalsIgnoreCase("giveitem"))) {
            List<String> players = new ArrayList<>();
            if (args[0].equalsIgnoreCase("follow")) players.add("stop");
            for (Player p : Bukkit.getOnlinePlayers()) {
                players.add(p.getName());
            }
            return players.stream()
                    .filter(p -> p.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("race")) {
            return List.of("create", "addring", "start", "stop", "top", "delete").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("race") && !args[1].equalsIgnoreCase("stop")) {
            return MagicCarpet.getInstance().getRaceManager().getTrackNames().stream()
                    .filter(s -> s.toLowerCase().startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
