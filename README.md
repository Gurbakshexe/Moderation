# Moderation 1.0

One jar for **Velocity**, **Paper** and **Folia** (1.21.1 – 26.3). Punishments are stored in a shared
MySQL/MariaDB database (the Pterodactyl panel databases work), so a ban or mute applies on the proxy and
every backend server.

## Install

1. Create a database in the Pterodactyl panel (Databases tab).
2. Put `Moderation-1.0.jar` in `plugins/` of the proxy **and** every backend server.
3. Start once, then edit `plugins/Moderation/config.yml` with the same database details on every instance and set a
   different `settings.server-name` per server. Restart.

Mutes are enforced by the backend servers (Velocity cannot cancel signed chat), so install the jar on them too.

## Commands and permissions

| Command | Permission |
|---|---|
| `/ban <player> <reason>` | `moderation.ban` |
| `/tempban <player> <duration> <reason>` | `moderation.tempban` |
| `/unban <player>` | `moderation.unban` |
| `/banip <player> <reason>` | `moderation.banip` |
| `/unbanip <player>` | `moderation.unbanip` |
| `/kick <player> <reason>` | `moderation.kick` |
| `/mute <player> <reason>` | `moderation.mute` |
| `/tempmute <player> <duration> <reason>` | `moderation.tempmute` |
| `/unmute <player>` | `moderation.unmute` |
| `/history <player>` | `moderation.history` |
| `/checkban <player>` | `moderation.checkban` |
| `/moderation reload` | `moderation.reload` |

Extra nodes: `moderation.notify` (receive staff alerts) and `moderation.bypass` (cannot be punished).
Durations: `30m`, `12h`, `7d`, `2w`, `1mo`, `1y`, `1d12h`.

Players must have joined the network once before they can be punished (their name and IP are recorded at login).

## Build

`mvn clean package` → `target/Moderation-1.0.jar` (built automatically by GitHub Actions).
