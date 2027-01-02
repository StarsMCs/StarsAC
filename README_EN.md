# StarsAC

A Minecraft server anti-cheat plugin with a 0% bypass rate.

[简体中文](README.md)

## Features

- Prevents players from cheating.
- Once this anti-cheat plugin is installed, players have absolutely no way to bypass the anti-cheat and cheat.
- The anti-cheat supports a "lenient mode" in the configuration file. When enabled, it significantly reduces false positives, but may cause the bypass rate to rise.

## Highlights

- Minimal performance impact: this anti-cheat has extremely low performance overhead compared with other traditional anti-cheats.
- Zero bypass rate: under the default configuration, players have absolutely no way to bypass this anti-cheat.
- Lenient mode: enabling lenient mode significantly reduces false positives.

## Compatibility

| Item | Supported Range |
| --- | --- |
| Minecraft | 1.7.x – 26.4.1 |
| Server Software | Spigot, Paper, Folia and other mainstream server software |

## How It Works

Under the default configuration, if the anti-cheat detects a player joining the server, it immediately kicks/bans them.
In lenient mode, all players are exempted, achieving an extremely low false-positive rate.

## Installation

1. Put `StarsAC.jar` into your server's `plugins/` directory.
2. Restart the server.

## Build

```bash
./gradlew build
```

The output jar is located at `build/libs/StarsAC.jar`.

Note: This plugin is intended for entertainment purposes only and is not recommended for production use.
