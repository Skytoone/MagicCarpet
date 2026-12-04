package fr.skynex.magiccarpet.hook;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import fr.skynex.magiccarpet.MagicCarpet;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;

public class WorldGuardHook {

    /**
     * Evaluates if the user has permission to fly/summons carpet in the targeted physical Location.
     * Handles full cascading dynamic priority checks (Flags & Direct Region Blocks).
     */
    public static boolean isFlightAllowed(Player player, Location loc) {
        MagicCarpet plugin = MagicCarpet.getInstance();
        fr.skynex.magiccarpet.CarpetConfig config = plugin.getCarpetConfig();
        
        boolean respectFly = config != null ? config.hooksWorldGuardRespectFlyFlag : true;
        List<String> blockedRegions = config != null ? config.hooksWorldGuardBlockedRegions : java.util.Collections.emptyList();
        
        try {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            if (container == null) return true;
            
            RegionManager manager = container.get(BukkitAdapter.adapt(loc.getWorld()));
            if (manager == null) return true;
            
            BlockVector3 pt = BlockVector3.at(loc.getX(), loc.getY(), loc.getZ());
            ApplicableRegionSet set = manager.getApplicableRegions(pt);
            
            // 1. Direct Region Lock Enforcement
            for (ProtectedRegion region : set) {
                if (blockedRegions.contains(region.getId())) {
                    return false;
                }
            }
            
            // 2. Native Fly Flag Resolution (Dynamically queried from registry)
            if (respectFly) {
                com.sk89q.worldguard.protection.flags.Flag<?> flag = WorldGuard.getInstance().getFlagRegistry().get("fly");
                if (flag instanceof StateFlag stateFlag) {
                    WorldGuardPlugin wgPlugin = WorldGuardPlugin.inst();
                    if (wgPlugin != null) {
                        com.sk89q.worldguard.LocalPlayer localPlayer = wgPlugin.wrapPlayer(player);
                        if (localPlayer != null) {
                            StateFlag.State state = set.queryState(localPlayer, stateFlag);
                            if (state == StateFlag.State.DENY) {
                                return false;
                            }
                        }
                    }
                }
            }
        } catch (NoClassDefFoundError | Exception e) {
            // Catch runtime mismatches gracefully
            return true;
        }
        
        return true;
    }
}
