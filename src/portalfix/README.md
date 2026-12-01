# mc-vplus Portal Fix

A tiny client-side Fabric mod for the mc-vplus pack (Minecraft 26.3).

**Problem:** with Immersive Portals Reborn 7.0.18 and TCDCommons 5.9.1 (used by
Better Stats), the client crashes with a `StackOverflowError` as soon as a
portal's far side loads. Immersive Portals builds a world for the other side;
TCDCommons' world-init hook queues a task; Immersive Portals wraps that task to
run "inside" the world that isn't finished yet, which starts building it again.

**Fix:** while Immersive Portals is building a dimension's world, tasks that ask
to switch into that same dimension run directly instead (vanilla behaviour).
See `src/fredo/mcvplus/portalfix/mixin/ClientWorldLoaderMixin.java`.

If Immersive Portals is missing or its methods change, the patch doesn't apply
(non-required mixin) instead of crashing.

**Build:** `./build.sh` (JDK 25+, `jq`, `curl`). Output:
`mcvplus-portalfix-<version>.jar`, copied to `../../mods/`.
