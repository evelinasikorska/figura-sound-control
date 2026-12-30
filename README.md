# Figura Sound Control

Control the sound of your own NoFigura avatar, all other avatars, or individual players. Changes are local to your client.

[Download the JAR](https://github.com/evelinasikorska/figura-sound-control/releases/latest)

## Install

Put the JAR in your client’s `mods` folder, replacing any previous Figura Sound Control JAR. You need Minecraft Java 26.3, Java 25, Fabric Loader 0.20.1 or later, NoFigura 0.1.6.14 (build `86f7203f`), Mod Menu 21.0.0 or later, and Fabric API.

The settings open the first time you reach the main menu. To change them later, open **Mod Menu → Figura Sound Control → Settings**.

## Player controls in 1.1.0

- Aim at a player and tap **Y** to mute or unmute their Figura sounds. Hold for 400 ms to open **Advanced settings** at their row. Hold without a target for the full online list. Rebind under **Controls → Multiplayer**.
- The binding uses the visible player hitbox without a separate range cap. Aim at the player’s body when a custom model extends beyond it. A short tap with no target does nothing.
- Search by player name. Drag the slider for an independent 0–100% level. **Right-click** to follow the main volume again, keeping the mute and favorite settings.
- The note button toggles mute. Dragging to zero remembers the level from before the drag. Unmuting restores that level or follows the current main volume if the player had no override.
- Star players to add them to favorites. Choose whether the main **Other avatars** switch mutes everyone or leaves favorites audible. A personal mute always wins. The main volume slider sets the default for players without an override.
- A quick toggle gives local chat and HUD feedback. A crossed-out blue note marks a personal mute to the left of the name. Hide these badges in **Advanced settings**.

Both custom sounds and Minecraft sounds started by NoFigura’s Lua API are adjusted live, including active loops. Normal game audio and voice chat are unaffected. Your own avatar retains separate controls. The interface supports English and Russian.

Settings are stored locally in `config/figura-sound-control.json`. Player choices follow UUIDs across sessions and servers. Existing global settings are retained when upgrading from 1.0.4.

## Build

Run `./build.ps1` in PowerShell with the required dependencies installed in a PrismLauncher 26.3 instance. Use `-PrismRoot`, `-Instance`, or `-Jdk` to override the defaults.
