# Finishers 0.3 - Fabric, Minecraft 1.21.11

Not compiled or tested yet. If the build shows errors, send them to Claude.

## Build
GitHub Actions (`build.yml`), or with JDK 21 run `gradlew build`.
Put `build/libs/finishers-0.9.0.jar` and Fabric API in `mods`.

## Try it
- `/finisher test` (random), or `/finisher test blade|behead|impale|tornado|smash|archer|beg|air|circle|swing|storm|blink`
- `/finisher mobs` also triggers on mobs, for solo testing
- Stand on flat ground with a sword and armour on to see it best

## Who sees it
You always do. Others need the mod, and the server or LAN host needs it too.

## 0.3
- The finisher matches the kill weapon: sword, axe, mace, trident/spear, bow/crossbow, anything else.
- `/finisher test` uses the item in your hand. `/finisher flash` turns screen flashes off or on.
