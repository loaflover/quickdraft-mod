# Quickdraft

Makes the server draw maps faster, with exactly the same result.

Whenever someone holds a map, the server redraws part of it 20 times a second. Quickdraft does the same drawing with
less work: it counts colours in plain arrays, reads blocks directly, and skips pixels nobody will see.

- Install it on the server, or in your own game for single player. Players joining a server do not need it.
- No settings.
- `/quickdraft test` (operators) draws a blank map both ways where you stand, compares the colours after every
  tick and prints the times. Add a map scale from 0 to 4 if you like. The server pauses for a few seconds while it runs.
- If another mod changes how maps are drawn, such as Supplementaries or Map Atlases, Quickdraft steps aside and says so
  in the log. Nothing breaks, but nothing gets faster either.
- A blank map fills in as fast as it does without Quickdraft. Only the work for the server gets smaller.
- Maps of the Nether are not changed.
- Safe to add and remove at any time.

## Building

Needs Java 21; Java 17 is downloaded automatically for Forge.

- Everything: `./gradlew build` (on Windows: `gradlew.bat build`)
- One version: `./gradlew :fabric-1.20.1:build`
- Finished files: `<version>/build/libs/`
