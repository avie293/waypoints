# Changelog

## Unreleased

## 3.1.1+26.4 - 2026-12-21

|         | Fabric | NeoForge |
|---------|--------|----------|
| 26.4.1  | Yes    | Yes      |
| 26.4    | Yes    | Yes      |

### Fixed
- Fixed waypoints being drawn over the hotbar, chat, titles, the action bar and the rest of the HUD, they are now drawn behind it

## 3.1.0+26.4 - 2026-12-18

|         | Fabric | NeoForge |
|---------|--------|----------|
| 26.4.1  | Yes    | Yes      |
| 26.4    | Yes    | Yes      |

### Added
- Added an export and import of the waypoints of all worlds and servers to move them to another instance, found under "Import & Export" in the settings

### Changed
- TabbyLib is no longer required, the settings screen is now part of the mod
- Redesigned the settings screen with the sections on the left and their settings on the right
- Moved the settings file to `config/avies-waypoints.json`, existing settings are kept
- The result of importing waypoints from Xaero's Minimap with the button is now shown in the settings screen instead of the chat
- NeoForge 26.4.0.6-beta or newer is now required

### Fixed
- Fixed the mod not loading on NeoForge 26.4.0.6-beta and newer

## 3.0.0 - 2026-12-10

|         | Fabric | NeoForge |
|---------|--------|----------|
| 26.4    | Yes    | Yes      |

### Changed
- Updated to Minecraft 26.4
- TabbyLib 3.0.0 or newer is now required

## 2.0.0 - 2026-11-14

|         | Fabric | NeoForge |
|---------|--------|----------|
| 26.3    | Yes    | Yes      |

### Added
- Added waypoints with a name, initials, coordinates and one of 21 colors, saved per world, server and dimension
- Added a waypoint list to edit, share, hide, show, delete and teleport to waypoints, with multi-selection
- Added sharing waypoints in chat, compatible with Xaero's Minimap
- Added a one-time import of waypoints from Xaero's Minimap when joining a world
- Added death waypoints, with older deaths kept as "Old Death #N"
- Added optional player heads and waypoints on the locator bar
- Added settings for distance and name display, size, opacity and maximum distance
