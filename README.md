# Figura Sound Control

Mute or adjust the volume of your own and other NoFigura avatars independently.

[Download the JAR](https://github.com/evelinasikorska/figura-sound-control/releases/latest)

## Install

Put the JAR in your client’s `mods` folder, replacing any previous Figura Sound Control JAR. You need Minecraft Java 26.3, Java 25, Fabric Loader 0.20.1 or later, NoFigura 0.1.6.14 (build `86f7203f`), Mod Menu 21.0.0 or later, and Fabric API.

The settings open the first time you reach the main menu. To change them later, open **Mod Menu → Figura Sound Control → Settings**.

## Features

- Separate mute switches and 0–100% volume sliders for your avatar and other avatars.
- Applies to custom audio and vanilla sounds played through NoFigura’s Lua API.
- Changes take effect immediately and stay saved between sessions.
- English and Russian interface. Client-side only.

## Build

Run `./build.ps1` in PowerShell with the required dependencies installed in a PrismLauncher 26.3 instance. Use `-PrismRoot`, `-Instance`, or `-Jdk` to override the defaults.
