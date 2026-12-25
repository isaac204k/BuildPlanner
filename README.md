# Build Planner (Fabric, Minecraft 26.4)

**Status: source code only. It has not been compiled or tested.**

## Get the .jar (nothing to install)
1. Create a new repository on github.com.
2. Upload the *contents* of this folder, including the hidden `.github` folder
   (GitHub Desktop keeps it; browser drag-and-drop may skip it).
3. Open the **Actions** tab, open the latest run and download `build-planner-jar`.
4. If the run fails, copy the red compiler errors and send them back to get them fixed.

Local alternative: install JDK 25 and Gradle 9.8.0, then run `gradle build`. The jar is in `build/libs/`.

## Install
1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.4 (fabricmc.net/use).
2. Put `build-planner-1.0.0+26.4.jar` (not the `-sources` one) and Fabric API for 26.4 in `.minecraft/mods`.
3. Set the game language to Español (España). Press **P** in a world (changeable in Controls).

## Use
- In the item list, click rows to select several. `[-]`/`[+]` change by 1 (left click) or 64 (right click).
- "Origen: inventario" lists only the items you are carrying.
- Only the project shown on the HUD (★) counts pickups. Progress is separate per world or server address.

## Counting limits (client-side only)
- Counts items picked up from the ground. Items taken from crafting tables, furnaces,
  chests or trades are **not** counted: adjust those by hand in the edit screen.
- Dropping items and picking them up again (or recovering them after death) counts again.
- If you place the same block in the exact moment you pick it up, the count can fall slightly short.
- Worlds behind one server address (proxy networks) share progress.

## Test checklist
Pick up 64 stone (+64); put it in a chest and place some (unchanged); pick up 128 (192);
pick up a stack with an almost full inventory (only what fits); restart the game (saved).

Data file: `config/buildplanner.json` (backup: `.bak`).
