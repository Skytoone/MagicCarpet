package fr.skynex.magiccarpet.race;

import fr.skynex.magiccarpet.MagicCarpet;
import fr.skynex.magiccarpet.util.ColorUtils;
import fr.skynex.magiccarpet.util.FoliaScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RaceManager {

    public static class RaceTrack {
        public final String name;
        public final List<Location> rings = new ArrayList<>();
        public double reward = 500.0;
        public final Map<String, Long> bestTimes = new LinkedHashMap<>();

        public RaceTrack(String name) {
            this.name = name;
        }
    }

    private static class ActiveRace {
        final RaceTrack track;
        int ringIndex = 0;
        final long startTime = System.currentTimeMillis();
        final BossBar bar;
        FoliaScheduler.RepeatingTask task;

        ActiveRace(RaceTrack track, BossBar bar) {
            this.track = track;
            this.bar = bar;
        }
    }

    private final MagicCarpet plugin;
    private final File file;
    private final Map<String, RaceTrack> tracks = new ConcurrentHashMap<>();
    private final Map<UUID, ActiveRace> activeRaces = new ConcurrentHashMap<>();

    public RaceManager(MagicCarpet plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "races.yml");
        load();
    }

    public boolean createTrack(String name) {
        String key = name.toLowerCase();
        if (tracks.containsKey(key)) return false;
        tracks.put(key, new RaceTrack(key));
        save();
        return true;
    }

    public boolean deleteTrack(String name) {
        RaceTrack removed = tracks.remove(name.toLowerCase());
        if (removed != null) {
            save();
            return true;
        }
        return false;
    }

    public boolean addRing(String name, Location loc) {
        RaceTrack track = tracks.get(name.toLowerCase());
        if (track == null) return false;
        track.rings.add(loc.clone());
        save();
        return true;
    }

    public RaceTrack getTrack(String name) {
        return tracks.get(name.toLowerCase());
    }

    public Set<String> getTrackNames() {
        return tracks.keySet();
    }

    public boolean isInRace(Player player) {
        return player != null && activeRaces.containsKey(player.getUniqueId());
    }

    public Map<String, Long> getRaceLeaderboard(String name) {
        if (name == null) return Collections.emptyMap();
        RaceTrack t = tracks.get(name.toLowerCase());
        return t != null ? Collections.unmodifiableMap(t.bestTimes) : Collections.emptyMap();
    }

    public boolean startRace(Player player, String name) {
        RaceTrack track = tracks.get(name.toLowerCase());
        if (track == null || track.rings.isEmpty()) return false;
        fr.skynex.magiccarpet.api.events.CarpetRaceStartEvent startEvent =
                new fr.skynex.magiccarpet.api.events.CarpetRaceStartEvent(player, track.name);
        Bukkit.getPluginManager().callEvent(startEvent);
        if (startEvent.isCancelled()) return false;
        stopRace(player, false);

        if (plugin.getCarpetManager().getSession(player.getUniqueId()) == null) {
            plugin.getCarpetManager().toggleCarpet(player);
        }

        BossBar bar = Bukkit.createBossBar("🏁 Course: " + track.name + " | Anneau 1/" + track.rings.size(), BarColor.YELLOW, BarStyle.SOLID);
        bar.addPlayer(player);
        ActiveRace active = new ActiveRace(track, bar);
        activeRaces.put(player.getUniqueId(), active);

        player.teleport(track.rings.get(0));
        player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.8f, 1.2f);

        active.task = FoliaScheduler.runTimer(plugin, player, () -> {
            if (!player.isOnline() || !activeRaces.containsKey(player.getUniqueId())) {
                stopRace(player, false);
                return;
            }
            if (plugin.getCarpetManager().getSession(player.getUniqueId()) == null) {
                stopRace(player, true);
                return;
            }
            Location target = active.track.rings.get(active.ringIndex);
            drawRing(player, target, Particle.HAPPY_VILLAGER);
            if (active.ringIndex + 1 < active.track.rings.size()) {
                drawRing(player, active.track.rings.get(active.ringIndex + 1), Particle.END_ROD);
            }
            long elapsed = System.currentTimeMillis() - active.startTime;
            active.bar.setTitle(String.format("🏁 %s | Anneau %d/%d | %.1fs", active.track.name, active.ringIndex + 1, active.track.rings.size(), elapsed / 1000.0));
            active.bar.setProgress((double) active.ringIndex / Math.max(1, active.track.rings.size()));

            if (player.getWorld().equals(target.getWorld()) && player.getLocation().distanceSquared(target) <= 9.0) {
                active.ringIndex++;
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
                if (active.ringIndex >= active.track.rings.size()) {
                    finishRace(player, active, elapsed);
                }
            }
        }, 1L, 2L);
        return true;
    }

    private void finishRace(Player player, ActiveRace active, long elapsedMs) {
        stopRace(player, false);
        Bukkit.getPluginManager().callEvent(new fr.skynex.magiccarpet.api.events.CarpetRaceFinishEvent(player, active.track.name, elapsedMs));
        double sec = elapsedMs / 1000.0;
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
        player.sendMessage(ColorUtils.parse("&a🏁 Course &e" + active.track.name + " &aterminée en &b" + String.format("%.2f", sec) + "s &a!"));

        Long prev = active.track.bestTimes.get(player.getName());
        if (prev == null || elapsedMs < prev) {
            active.track.bestTimes.put(player.getName(), elapsedMs);
            save();
            player.sendMessage(ColorUtils.parse("&6★ Nouveau record personnel !"));
        }
        if (plugin.getEconomy() != null && active.track.reward > 0) {
            plugin.getEconomy().depositPlayer(player, active.track.reward);
            player.sendMessage(ColorUtils.parse("&e+ " + plugin.getEconomy().format(active.track.reward) + " &7(Récompense de course)"));
        }
    }

    public void stopRace(Player player, boolean notify) {
        ActiveRace active = activeRaces.remove(player.getUniqueId());
        if (active != null) {
            if (active.task != null) active.task.cancel();
            active.bar.removeAll();
            if (notify) {
                player.sendMessage(ColorUtils.parse("&c🏁 Course annulée."));
            }
        }
    }

    private void drawRing(Player player, Location center, Particle particle) {
        if (!player.getWorld().equals(center.getWorld())) return;
        for (int i = 0; i < 12; i++) {
            double a = (2 * Math.PI * i) / 12.0;
            Location p = center.clone().add(Math.cos(a) * 2.2, Math.sin(a) * 2.2, 0);
            player.spawnParticle(particle, p, 1, 0, 0, 0, 0);
        }
    }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = cfg.getConfigurationSection("tracks");
        if (sec == null) return;
        for (String name : sec.getKeys(false)) {
            RaceTrack t = new RaceTrack(name);
            t.reward = sec.getDouble(name + ".reward", 500.0);
            List<Location> locs = (List<Location>) sec.getList(name + ".rings");
            if (locs != null) t.rings.addAll(locs);
            ConfigurationSection times = sec.getConfigurationSection(name + ".best-times");
            if (times != null) {
                for (String p : times.getKeys(false)) {
                    t.bestTimes.put(p, times.getLong(p));
                }
            }
            tracks.put(name.toLowerCase(), t);
        }
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (RaceTrack t : tracks.values()) {
            cfg.set("tracks." + t.name + ".reward", t.reward);
            cfg.set("tracks." + t.name + ".rings", t.rings);
            for (Map.Entry<String, Long> e : t.bestTimes.entrySet()) {
                cfg.set("tracks." + t.name + ".best-times." + e.getKey(), e.getValue());
            }
        }
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException ignored) {}
    }

    public void cleanup() {
        for (UUID uuid : new ArrayList<>(activeRaces.keySet())) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) stopRace(p, false);
        }
        activeRaces.clear();
    }
}
