# Oona

Oona client for Minecraft 26.2 (Fabric): the Carrot base plus PvP modules, a shader and
resource pack library, a new title screen and an Iris + Sodium setup.

Build: push to GitHub, open Actions, download the `oona-client` artifact (`oona-client-26.2.jar`).
Put only that jar in your mods folder (plus Fabric API).

PvP: Variety, PvP God, Aimbot, Aim Control, High Damage, Reach, Auto Pots, Auto Totem,
Auto Bridge, Auto Clutch, BedWars Assist. Util: Speed Mine, Xray.
Every toggle has a card in the mod menu and a keybind (Controls > Oona).
Settings page: Right Shift, or the gear on the title. GAME tab opens the vanilla option pages, OONA tab switches every module.
Default keys: V variety, U god, H aimbot, G totem, K bridge, J xray, O library.

Library (Ctrl+S in a world, or O): shaders and resource packs; drop a .zip on the window to add your own.
Shaders run on the bundled Iris + Sodium.

Branding lives in `branding/` (logo.png is the 256x256 texture used everywhere) and `tools/merge.py`
(renames the visible text in the original classes). Settings: `config/carrotmods.json`.


## This update

- Calm blurred background across every Oona page (no neon/orange glow).
- In-game mod menu (Ctrl+M, or the grid icon): search, favorites, category filters, right-click (or
  the gear) for a mod's settings with a live preview on the right.
- New mods: ESP (glow through walls), Trigger Bot, Fast Place, Oona Boost (an FPS mode).
- New HUD mods: Armor Status, Clock, Memory, Potion Effects.
- Profiles page: create/switch offline profiles, pick a skin and cape (built-in cloaks or your own
  PNGs in oona/skins and oona/capes), import a premium account's skin by username. Shows in game.
- Mod Store page: search and install Fabric mods for this game version from Modrinth, one click,
  downloads checked by hash. Restart after installing.
