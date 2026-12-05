# 🪄 MagicCarpet

<div align="center">

[![Plugin Version](https://img.shields.io/badge/Version-1.0.4-00FFFF?style=for-the-badge&logo=minecraft)](https://github.com/Skytoone/MagicCarpet)
[![Java Version](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk)](https://www.oracle.com/java/)
[![Platform](https://img.shields.io/badge/Platform-Paper%20%7C%20Folia%201.21%2B-005B9A?style=for-the-badge)](https://papermc.io/)
[![JitPack](https://img.shields.io/jitpack/v/github/Skytoone/MagicCarpet?style=for-the-badge&color=2E7D32&logo=jitpack)](https://jitpack.io/#Skytoone/MagicCarpet)
[![bStats](https://img.shields.io/bstats/servers/31269?style=for-the-badge&label=Servers&color=7B68EE)](https://bstats.org/plugin/bukkit/MagicCarpet/31269)

**Modern flying carpet system for Minecraft powered by `BlockDisplay` & `ItemDisplay` entities.**

*Smooth kinematics, CustomModelData & custom 3D models, Workshop upgrades, aerial races, and a multi-module Developer API.*

</div>

---

## 🌟 Overview

**MagicCarpet** replaces legacy wool-block flying carpets with modern Minecraft `Display` entities (`BlockDisplay` and `ItemDisplay`), featuring:

- **Folia & Paper 1.21+ Ready**: Region-safe scheduling via `FoliaScheduler`.
- **Unroll & Banking Kinematics**: Z-axis unroll animation on summon, dynamic roll banking when turning, and storm roll turbulence.
- **Custom 3D Models**: Supports vanilla `CustomModelData` as well as `nexo:<id>`, `oraxen:<id>`, and `itemsadder:<id>` directly in `gui.yml`.
- **Energy & Fuel System**: Optional flight energy bar (BossBar) with configurable drain (moving/stationary) and right-click fuel items (`AMETHYST_SHARD`, `GLOWSTONE_DUST`, `ENDER_PEARL`, `NETHER_STAR`).
- **Acrobatics & Social Flight**: Speed boosts (`/mc boost`), barrel rolls (`/mc roll`), tandem passenger seats (`/mc invite`), formation flight (`/mc follow`), carpet horn (`/mc horn`), and parking/exhibition (`/mc park`).
- **Aerial Races (Time Trials)**: Floating particle ring circuits (`/mc race`), live BossBar timer, per-track leaderboards, and Vault rewards.
- **Physical Rolled Carpet Item**: Craftable or admin-issued item (`/mc giveitem`) storing style material and speed bonus in PersistentDataContainer.

---

## 🛠️ Workshop Upgrades (`/mc workshop` | `/mc forge`)

Players upgrade their carpet persistently (stored in `PersistentDataContainer`) using **Vault** economy:

| Upgrade | Levels | Effect | Default Costs |
|---|---|---|---|
| **Motor** | 1 – 5 | Increases flight speed (`walk-speed` + `0.05` per level) | `1,000` / `5,000` / `10,000` / `25,000` |
| **Battery** | 1 – 5 | Reduces energy drain by `15%` per level (up to `-60%`) | `1,000` / `5,000` / `10,000` / `25,000` |
| **Exhaust** | 1 – 5 | Unlocks particle trails (`END_ROD` → `FLAME` → `SOUL_FIRE_FLAME` → `DRAGON_BREATH` → `TOTEM_OF_UNDYING`) | `2,000` / `7,500` / `15,000` / `35,000` |
| **Cabin** | 1 – 4 | Unlocks passenger seats (1 to 4 seats) | `5,000` / `15,000` / `30,000` (`config.yml`) |
| **Saddlebag (Bag)** | 0 – 3 | Unlocks flying storage (`/mc bag`: `9` / `18` / `27` slots) + chest visual | `2,500` / `7,500` / `15,000` |
| **Dynamic Light** | 0 – 1 | Places a temporary `LIGHT` block around the player in flight | `3,000` |
| **Magnet** | 0 – 2 | Pulls nearby item drops and XP orbs (`3.5` / `5.5` block radius) | `4,000` / `12,000` |
| **Solar Panel** | 0 – 2 | Regenerates `+0.5` / `+1.0` energy/s outdoors in daylight | `5,000` / `15,000` |

---

## 🛡️ Protection & Plugin Integrations

| Plugin | Integration |
|---|---|
| **WorldGuard** | Respects `fly` region flag and `hooks.worldguard.blocked-regions` in `config.yml` |
| **Lands / GriefPrevention / Towny / PlotSquared / BentoBox / SuperiorSkyblock2** | Checks claim/island membership before allowing summon or flight entry |
| **CombatLogX / PvPManager / DeluxeCombat** | Syncs with internal combat-tag to block carpet summoning during PvP |
| **Vault** | Economy provider for Workshop upgrades and Race rewards |
| **PlaceholderAPI** | Exposes `%magiccarpet_*%` placeholders |
| **Nexo / Oraxen / ItemsAdder** | Resolves `nexo:<id>`, `oraxen:<id>`, `itemsadder:<id>` styles in `gui.yml` |

---

## 📜 Commands & Permissions

Main command: `/magiccarpet` (aliases: `/mc`, `/carpet`)

| Command | Permission | Default | Description |
|---|---|---|---|
| `/mc` | `magiccarpet.use` | `true` | Toggle your magic carpet on or off |
| `/mc set` | `magiccarpet.use` | `true` | Open the Carpet Styles GUI (`gui.yml`) |
| `/mc park` | `magiccarpet.park` | `true` | Park your active carpet on the ground with a hologram |
| `/mc unpark` / `recover` | `magiccarpet.park` | `true` | Reclaim your parked carpet within 4 blocks |
| `/mc workshop` / `forge` | `magiccarpet.workshop` | `true` | Open the Carpet Workshop upgrades GUI |
| `/mc bag` | `magiccarpet.bag` | `true` | Open your flying Saddlebag storage |
| `/mc autopilot <x> <y> <z> \| to <player> \| stop` | `magiccarpet.autopilot` | `true` | Engage or stop autopilot flight |
| `/mc follow <player \| stop>` | `magiccarpet.follow` | `true` | Follow another player's carpet in formation |
| `/mc boost` | `magiccarpet.boost` | `true` | Trigger temporary speed boost |
| `/mc roll` | `magiccarpet.roll` | `true` | Perform a 360° barrel roll |
| `/mc horn` | `magiccarpet.horn` | `true` | Sound the carpet horn with a particle ring |
| `/mc invite <player>` | `magiccarpet.invite` | `true` | Invite a passenger onto your carpet |
| `/mc accept <player>` | `magiccarpet.invite` | `true` | Accept a passenger invitation |
| `/mc eject <player>` / `ejectall` | `magiccarpet.invite` | `true` | Eject one or all passengers |
| `/mc race <start \| stop \| top> <track>` | `magiccarpet.race` | `true` | Start/stop an aerial race or view top 5 times |
| `/mc race <create \| addring \| delete> <track>` | `magiccarpet.race.admin` | `op` | Create/manage aerial race circuits and rings |
| `/mc giveitem <player> [material] [speedBonus]` | `magiccarpet.admin.giveitem` | `op` | Give a physical rolled carpet item |
| `/mc <player>` | `magiccarpet.admin.others` | `op` | Toggle carpet state for another player |
| `/mc offall` | `magiccarpet.admin.offall` | `op` | Globally deactivate all active carpets |
| `/mc reload` | `magiccarpet.reload` | `op` | Reload `config.yml`, `gui.yml`, and `messages.yml` |
| *(Bypass Claims)* | `magiccarpet.bypass.claims` | `op` | Bypass WorldGuard and claim flight restrictions |

---

## 📊 PlaceholderAPI Support

| Placeholder | Description | Example Output |
|---|---|---|
| `%magiccarpet_active%` | Whether the player's carpet is active | `true` / `false` |
| `%magiccarpet_energy%` | Current carpet energy (rounded integer) | `85` |
| `%magiccarpet_speed%` | Player's current walk speed | `0.45` |
| `%magiccarpet_style%` | Selected material or custom item ID | `BLUE_STAINED_GLASS` |
| `%magiccarpet_motor_level%` | Current Motor upgrade level | `3` |
| `%magiccarpet_autopilot%` | Whether autopilot is currently active | `true` / `false` |

---

## ⚙️ Configuration Files

- `config.yml`: Movement speed (`walk-speed`), `disabled-worlds`, `enable-combat-tag` & `combat-duration`, `default-size`, `default-material`, `enable-glow` & `glow-color`, `energy.*` (drain rates, `charge-items`, `boss-bar`), `limits.*` (`max-height`, `min-height`, `safe-logout-teleport`, `idle-despawn-seconds`), `hooks.worldguard.*`, `cooldowns.summon-cooldown`, `rendering.*` (`force-full-brightness`, `vertical-offset`), and `features.*` (`autopilot`, `acrobatics`, `cabin`).
- `gui.yml`: Style selector menu slots, permissions, lore, particles, `glow-color`, `custom-model-data`, or custom plugin item IDs (`nexo:...`, `oraxen:...`, `itemsadder:...`).
- `messages.yml`: Customizable chat messages and prefix.
- `races.yml`: Persisted aerial race tracks, ring coordinates, rewards, and best times.

---

## 💻 Developer API (`MagicCarpet-API`)

**MagicCarpet** is split into `MagicCarpet-API` and `MagicCarpet-Core` and published via **JitPack**.

### 1. Add Repository & Dependency

#### Maven (`pom.xml`)
```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.Skytoone.MagicCarpet</groupId>
        <artifactId>MagicCarpet-API</artifactId>
        <version>1.0.4</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

#### Gradle (`build.gradle`)
```groovy
repositories {
    maven { url 'https://jitpack.io' }
}

dependencies {
    compileOnly 'com.github.Skytoone.MagicCarpet:MagicCarpet-API:1.0.4'
}
```

### 2. Accessing `MagicCarpetAPI`

```java
import fr.skynex.magiccarpet.api.MagicCarpetAPI;
import fr.skynex.magiccarpet.api.MagicCarpetProvider;

if (MagicCarpetProvider.isReady()) {
    MagicCarpetAPI api = MagicCarpetProvider.get();

    if (api.isCarpetActive(player)) {
        double energy = api.getEnergy(player);
        api.addEnergy(player, 25.0);
    }

    int motorLvl = api.getMotorLevel(player);
    int bagLvl = api.getBagLevel(player);
}
```

#### Available `MagicCarpetAPI` Methods
- **Session & Energy**: `isCarpetActive`, `toggleCarpet`, `getEnergy`, `setEnergy`, `addEnergy`, `getActivePilots`, `getCarpetLocation`, `getPassengers`, `openBag`
- **Upgrades**: `getMotorLevel`, `getBatteryLevel`, `getExhaustLevel`, `getCabinLevel`, `getBagLevel`
- **Flight & Speed**: `setSpeedMultiplier`, `getSpeedMultiplier`, `setStyle`, `startAutopilot`, `stopAutopilot`, `isAutopilotActive`, `followPlayer`, `stopFollowing`
- **Actions**: `triggerBoost`, `triggerRoll`, `triggerHorn`
- **Races & Parking**: `isInRace`, `startRace`, `stopRace`, `getRaceLeaderboard`, `getRaceTracks`, `getParkedCarpetCount`, `unparkAll`
- **Items**: `createRolledCarpet` (or `RolledCarpetBuilder.create()...build()`)
- **Extensibility**: `registerFlightCondition` / `unregisterFlightCondition`, `registerFuelProvider` / `unregisterFuelProvider`, `registerModelResolver` / `unregisterModelResolver`

#### Extension Hooks & Builder Example
```java
// Restrict flight in a custom minigame arena
api.registerFlightCondition((player, loc) -> !MyMinigame.isInArena(player));

// Register a custom fuel item
api.registerFuelProvider((player, item) -> item.getType() == Material.BLAZE_ROD ? 40.0 : 0.0);

// Register a custom 3D model resolver
api.registerModelResolver(id -> id.equals("myplugin:nimbus") ? MyModels.getNimbus() : null);

// Build a custom rolled carpet item
ItemStack customCarpet = fr.skynex.magiccarpet.api.builder.RolledCarpetBuilder.create()
        .material(Material.AMETHYST_BLOCK)
        .speedBonus(0.10f)
        .name("&d&lNimbus Légendaire")
        .addLore("&7Édition spéciale")
        .build();
```

### 3. Listening to API Events

Available events in `fr.skynex.magiccarpet.api.events`:
- `CarpetSummonEvent` *(Cancellable)*
- `CarpetDismissEvent`
- `CarpetUpgradeEvent` *(Cancellable — `getUpgradeType()`, `getOldLevel()`, `getNewLevel()`, `getCost()` / `setCost()`)*
- `CarpetBoostEvent` *(Cancellable)*
- `CarpetRollEvent` *(Cancellable)*
- `CarpetEnergyChangeEvent` *(Cancellable — `getCause()`, `getOldEnergy()`, `getNewEnergy()` / `setNewEnergy()`)*
- `CarpetStyleChangeEvent` *(Cancellable)*
- `CarpetParkEvent` & `CarpetUnparkEvent` *(Cancellable)*
- `CarpetPassengerEvent` *(Cancellable — `JOIN` / `EJECT`)*
- `CarpetAutopilotEvent` *(Cancellable)*
- `CarpetHornEvent` *(Cancellable)*
- `CarpetRaceStartEvent` *(Cancellable)*
- `CarpetRaceFinishEvent`

```java
import fr.skynex.magiccarpet.api.events.CarpetRaceFinishEvent;
import fr.skynex.magiccarpet.api.events.CarpetSummonEvent;
import fr.skynex.magiccarpet.api.events.CarpetUpgradeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class CarpetListener implements Listener {

    @EventHandler
    public void onSummon(CarpetSummonEvent event) {
        if (isRestrictedArena(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onUpgrade(CarpetUpgradeEvent event) {
        // Apply 20% VIP discount
        if (event.getPlayer().hasPermission("vip.discount")) {
            event.setCost(event.getCost() * 0.8);
        }
    }

    @EventHandler
    public void onRaceFinish(CarpetRaceFinishEvent event) {
        double seconds = event.getElapsedMs() / 1000.0;
        event.getPlayer().sendMessage("Track " + event.getTrackName() + " finished in " + seconds + "s!");
    }
}
```

---

## 📄 Credits

- Developed & Maintained by **Skynex / Skytoone**
- Built for Paper & Folia 1.21+ (Java 21)
