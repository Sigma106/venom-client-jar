# Venom Client (Fabric, Minecraft 1.21.11)

Not compiled or tested yet. If the build fails, send Claude the red error text.

## Build the .jar
GitHub: upload everything inside this folder (check `.github/workflows/build.yml` is there),
open "Actions", wait for the green tick, download "venomclient-jar".
On your PC: install JDK 21 and Gradle 9.2.1, then run `gradle build` (jar is in `build/libs`).

Install Fabric Loader for 1.21.11, then put the jar and Fabric API for 1.21.11 in `.minecraft/mods`.

## Controls
- Right Shift: menu. Left click = on/off, right click = set a key.
- Settings > Edit HUD positions: drag to move (snaps to edges, centre, thirds and other elements),
  hold Ctrl for slow precise dragging without snapping, arrows = 1 px, Shift+arrows = 10 px,
  right click = reset one, R = reset all.
- R (hold) in game: target lock, when Target Lock is on.

## Where things work
- Singleplayer only (off on servers and LAN): outlines, Target HUD, everything in the Player tab.

## Changed from 1.20.1
- The rearranged vanilla screens (server list, options, create world) were removed; they use vanilla layout.
