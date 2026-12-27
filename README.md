Wuxia Cultivation
A Fabric mod that brings xianxia-style cultivation, spiritual progression, and realm-based power to Minecraft.
Version: 1.0.0
Minecraft: 1.21.1
Mod loader: Fabric
Java: 21 or newer
License: CC0 1.0 Universal

Wuxia Cultivation turns survival into a cultivation journey. Meditate to gather Qi, advance through nine minor stages in each realm, hunt increasingly powerful creatures for Monster Cores, and break through to unlock new abilities. Your spiritual root, innate body, techniques, and the world around you all influence your path.
Features
Cultivation progression
- Seven major realms: Mortal, Qi Condensation, Foundation Establishment, Core Formation, Nascent Soul, Soul Transformation, and Ascension.
- Nine minor stages within each realm.
- Qi resource system: Qi regenerates passively and can be replenished faster through meditation.
- Breakthroughs: Reach the peak of Stage 9 and attempt a major realm breakthrough.
- Realm bonuses: Higher realms grant increasing maximum Qi, health, attack damage, movement speed, and new abilities.
- Persistent player progress: Cultivation state is saved with the world.
Abilities
- Qi Palm Strike (R): Spend Qi to unleash a direct attack. Damage and Qi cost scale with realm.
- Qinggong: From Qi Condensation, perform a Qi-powered mid-air jump and receive fall protection.
- Qi Flight: Flight unlocks at Foundation Establishment. It consumes Qi until Soul Transformation, where flight becomes unlimited.
- Divine Sense (X): Scan nearby entities, ores, valuable blocks, containers, or blocks matching a text query. Scan range improves with realm.
- Realm combat scaling: Cultivation affects combat strength and damage interactions.
- Bare-hand gathering: Higher realms improve unarmed mining speed and unlock harvesting of selected wood and ore blocks without a tool.
Spiritual constitution
- Spiritual Roots: None, Metal, Wood, Water, Fire, Earth, and the rare Heavenly Root. Root purity affects affinity bonuses.
- Innate Bodies: None, Yang Body, Sword Bone, and Jade Vessel. Each provides a different Qi-regeneration and combat-power balance.
- Biome blessings: Certain biome conditions can enhance cultivation benefits.
- Your initial root and body are rolled when your character first joins; administrators can change them with commands.
Elemental techniques
- Eight technique paths: Metal, Wood, Water, Fire, Lightning, Wind, Earth, and Sword.
- Cast your selected technique with Z and cycle the selected element with H.
- Techniques consume Qi, deal area damage, and have individual cooldowns.
- Techniques gain proficiency through use: Initiate → Adept → Master → Grandmaster. Higher proficiency improves damage and area while reducing cooldown.
- Some higher-level techniques can destroy nearby terrain. This is realm- and proficiency-gated; see Things to know below.
The world and its creatures
- Hostile mobs receive cultivation realms and minor stages, with stronger health and damage.
- Some mobs can spawn at an elevated stage or break through to a higher realm.
- Defeating mobs can drop Monster Cores, used to fuel progression. Bosses and higher-realm enemies have better core-drop guarantees.
- New players can be directed to a nearby village on first join (configurable).
Items
Item	Purpose
Mortal Beast Core	Refine for Qi and cultivation progress; associated with early progression.
Spirit Beast Core	Higher-tier cultivation material.
Earth Beast Core	Higher-tier cultivation material.
Heavenly Beast Core	High-tier cultivation material.
Restoration Pill	Restores cultivation after Qi Deviation has crippled your meridians.
Monster Cores are refined by right-clicking them. Their progress value is reduced when using cores far below your current realm. A Restoration Pill is consumed to recover from crippled meridians.
Controls
Default key bindings are listed below. You can change them in Minecraft's Options → Controls → Key Binds menu under the Wuxia Cultivation category.
Key	Action
R	Qi Palm Strike
V	Attempt stage advancement / realm breakthrough
G	Show cultivation status and abilities
X	Activate Divine Sense
C	Cycle Divine Sense filter
K	Open Wuxia configuration screen
Z	Cast selected elemental technique
H	Cycle elemental technique
Hold Sneak	Meditate and cultivate Qi / progress
The Divine Sense scan also has a client-side /sense <block-or-item-name> command to set a custom text query; press X to perform the scan. Use /wuxia help in-game for the available command syntax.
Getting started
1. Install Minecraft 1.21.1, Fabric Loader, and Fabric API.
2. Install the Wuxia Cultivation mod in your mods folder.
3. Launch the game and enter a world. Your initial constitution is assigned when you first join.
4. Hold Sneak to meditate, restore Qi, and build progress toward your next minor stage.
5. Hunt mobs and animals for Monster Cores. Right-click a core to refine it and gain additional Qi and progress.
6. When you reach the stage's progress requirement, press V to advance.
7. At Stage 9, prepare the required breakthrough catalyst before attempting the next realm.
Breakthroughs and Qi Deviation
Progression is designed to involve both meditation and combat:
- Meditation builds progress up to a bottleneck (half of the current realm's progress requirement by default).
- Monster Cores help you pass the bottleneck and reach the full requirement.
- Minor stages advance from 1 to 9. Major realm breakthroughs are attempted at Stage 9.
- A valid catalyst is the safe/orthodox route for a major breakthrough. The default requirements are:
Breakthrough	Combat trial kills	Catalyst
Mortal → Qi Condensation	10	1 Lapis Block
Qi Condensation → Foundation Establishment	25	1 Golden Apple
Foundation Establishment → Core Formation	50	1 Heart of the Sea
Core Formation → Nascent Soul	80	1 Nether Star
Nascent Soul → Soul Transformation	120	1 Dragon's Breath and 1 End Crystal
Attempting a breakthrough without the required catalyst is a gamble and can cause Qi Deviation. (The kill requirement is tracked as a combat trial; see the configuration and in-game feedback for the current server rules.)
- Qi Deviation cripples your meridians and prevents further cultivation until you consume a Restoration Pill.
- Ascension has an additional side-quest requirement by default. Server configuration can change or bypass this requirement.
Configuration
Press K in-game to open the Wuxia configuration screen. The current screen exposes settings for:
- Qi Palm Strike cooldown
- Divine Sense cooldown and duration
- Base Qi regeneration
- Flight Qi cost
- Ascension side-quest requirement
- An Ascension grant action (administrator/testing utility)
- Resetting defaults and saving/applying settings
The configuration file is created at:
.minecraft/config/wuxia.json
Additional settings in that file control settlement spawning, mob realms and their spawn chances, Ender Dragon realm capping, Monster Core progression requirements, and reckless breakthrough odds. Values are clamped to supported ranges when the config loads/saves.
Commands
Use /wuxia help in-game to see the registered command tree, or /wuxia help <topic> to filter it. Useful command groups include:
Command	Purpose
/wuxia	Show your cultivation status.
/wuxia help	List Wuxia commands.
/wuxia realms	List all cultivation realms.
/wuxia realms <realm>	Show details for a realm.
/wuxia stages	Show minor-stage information.
/wuxia cores	List Monster Core item IDs.
/wuxia root get <player>	Inspect a player's root and body.
/wuxia root set <player> <element> [purity]	Set a player's spiritual root and purity.
/wuxia root body <player> <body>	Set a player's innate body.
/wuxia realm set <player> <realm> [stage]	Set a player's realm and stage.
/wuxia realm give <player> [realms] [stages]	Advance a player's cultivation.
/wuxia realm remove <player> [realms] [stages]	Reduce a player's cultivation.
/wuxia give <player> <item> [count]	Give a Wuxia item.
Permission note: Administrative commands that modify another player's cultivation, root, body, or inventory require permission level 2 (operator on a standard server). Check /wuxia help for exact argument forms and suggestions.
Things to know
- This release targets Minecraft 1.21.1 only. The mod metadata requires Minecraft ~1.21.1 and Java 21 or newer.
- Fabric API is required. It is declared as a mod dependency.
- Install on the server and clients. Cultivation, combat, mob scaling, and much of the gameplay logic are server-side, while key bindings, HUD, configuration screen, and Divine Sense rendering are client-side. For multiplayer, use matching mod versions on the server and connecting clients.
- Back up worlds before installing/updating. The mod adds persistent player cultivation data and changes combat/progression behavior.
- Breakthrough catalysts matter. With the default configuration, meditation alone stops at half of the progress requirement. Monster Cores are needed to complete the bar.
- Reckless breakthroughs are dangerous. Failure causes Qi Deviation; keep a Restoration Pill available if you choose to gamble.
- Terrain destruction is possible. Elemental techniques can break nearby blocks once the required realm and proficiency are reached. Be careful when fighting near builds, and review server rules before enabling this gameplay on a shared world.
- Ascension is not an ordinary next step. It requires side-quest completion unless the server changes the relevant configuration. Ascension also has special damage/immortality rules.
- Mob difficulty is intentionally increased. Hostile mobs are assigned cultivation realms and stages; some can be stronger than their normal Minecraft equivalents.
- Bare-hand mining is progression-gated. Wood/planks, coal/copper ores, and higher-tier ores unlock at different realms; this is not a universal replacement for tools.
- Key bindings may conflict. Rebind them if another mod or your own controls use R, V, G, X, C, K, Z, or H.
- The mod is in active development. Balance, progression values, and features may change between releases.
Compatibility
Component	Version
Minecraft	1.21.1
Fabric Loader	0.16.0 or newer (project build currently uses 0.20.1)
Fabric API	0.116.19+1.21.1 (project build dependency)
Java	21+
No compatibility with other Minecraft versions is claimed by this release.
Building from source
Requirements: Java 21 and an internet connection for Gradle/dependency downloads.
git clone https://github.com/yellowbench18/Wuxia-Mod.git
cd Wuxia-Mod
./gradlew build
On Windows, use:
gradlew.bat build
The built mod JAR will be in build/libs/.
License
This project is distributed under CC0 1.0 Universal. See LICENSE for the full license text.
Credits
Created by yellowbench18. Built as a personal Wuxia/xianxia-inspired Minecraft mod project.
Have fun cultivating. May your breakthroughs be successful and your Qi never run dry.
