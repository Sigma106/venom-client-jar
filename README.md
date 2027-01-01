# Venom Client (Fabric, Minecraft 1.20.1)

Not compiled or tested yet. If the build fails, send Claude the red error text.

## Get the .jar with GitHub (free, no installs)
1. Make a free account on github.com and create a new repository.
2. Unzip this project on your computer.
3. In the repository: "Add file" > "Upload files", drag in EVERYTHING inside the venomclient folder.
4. Check that `.github/workflows/build.yml` is there. The web upload can skip folders starting with a dot.
   If it is missing: "Add file" > "Create new file", type `.github/workflows/build.yml` as the name,
   and paste in the contents of that file.
5. Open the "Actions" tab, wait for the green tick, download "venomclient-jar".

## Or build on your PC
Install JDK 17 and Gradle 8.8, open a terminal in this folder, run `gradle build`.
The jar is in `build/libs` (use the one without "sources" in its name).

## Install
Install Fabric Loader for 1.20.1, then put the jar and Fabric API for 1.20.1 in `.minecraft/mods`.

## Controls
- Right Shift: open the menu (change it in the Settings tab; Left Shift is also your crouch key).
- In a menu tab: left click = on/off, right click = set a key for that feature.
- R (hold): target lock, when Target Lock is on.
- World tab: right click "Rotate" to turn dummies by 45 degrees.

## Where things work
- Singleplayer only (off on servers and LAN): outlines, Target HUD, everything in the Player tab.
- Everywhere: menus, HUD, sky, shadow and block highlight colors, dummies and disguise (only you see them).
