# CurseForge page

**Name:** Quickdraft

**Summary:** Makes the server draw maps 1.5 to 2 times as fast, with exactly the same colours. Server-side, no settings.

**Categories:** Performance, Server Utility (check the names on the upload page)

**Versions:** Forge 1.20.1, Fabric 1.20.1 (needs Fabric API), NeoForge 1.21.1

**Description:**

Whenever someone holds a map, the server redraws part of it 20 times a second, for every player holding one.
Quickdraft does the same drawing with less work.

**What to expect**

- In our tests, maps were drawn 1.5 to 2 times as fast in most cases, and up to 4 times at the smallest map scale.
- The colours were identical in every comparison, at every map scale.
- A blank map fills in as quickly as it does without the mod. The server just works less for it.
- It only speeds up maps. If nobody on your server holds one, you will notice nothing.

**Check it yourself:** stand anywhere and type `/quickdraft test`. It draws the same map both ways, compares every
pixel after every tick and prints the times. The server pauses for a few seconds while it runs.

**Good to know**

- Only the server needs it. In single player, install it in your own game.
- Some mods change how maps are drawn, such as **Supplementaries** and **Map Atlases**. With those installed,
  Quickdraft steps aside. Nothing breaks, but nothing gets faster.
- Maps of the Nether are left alone.

You may use it in any modpack.
