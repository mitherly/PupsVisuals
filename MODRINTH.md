# PupsVisuals (Fabric 1.21.11)

**PupsVisuals** is a client-side aesthetics, HUD, and camera visuals mod for **Minecraft 1.21.11 (Fabric)** built with custom GLSL/SDF shaders, modular Liquid Glass UI, shader-style procedural skies, 3D cosmetics, and profile sharing.

> **Important Note for Servers**: By default, gameplay QoL helpers (`AutoSprint`, `SlotGuard`, `TotemSwap`, `QuickPearl`, `QuickHeal`, `ChestSwap`) are **disabled**. Always verify server rules before enabling slot-switching or auto-totem hotbar conveniences on multiplayer servers. No through-wall ESP, chest X-ray, or hidden player radar is included.

---

## Key Features

### Performance Optimization (`Optimization`)
- **Entity & Block-Entity Culling**: Zero-allocation cached line-of-sight occlusion culling for hidden mobs/entities plus configurable render distances for mobs, dropped items, XP orbs, and block entities (chests, banners, heads, tables; beacons stay visible).
- **Geometry & Layer Savings**: Smart interior leaf-face culling, distant sign 3D text culling, distant entity armor skip, entity shadow toggle, reduced precipitation mesh generation, and vignette skip.
- **CPU, Memory & Background**: Hard particle count cap + spawn-distance culling before object allocation, ambient random block display tick throttling (reducing vanilla's 1,334 block checks/tick), smart lightmap update throttling, and a 15 FPS unfocused window cap.

### Cinematic Sky & World Atmosphere
- **CineSky (GLSL Sky Shader)**: Custom procedural sky dome shader with Rayleigh/Mie atmospheric scattering, volumetric-style moving FBM clouds with sun/moon rim lighting, Milky Way band, twinkling starfield, and Aurora presets (`Shader Day`, `Golden Dusk`, `Aurora Sky`, `Sakura Dusk`, `Galaxy Night`, `Stormfront`).
- **Ambience & CustomFog**: Client-side time/weather control, sun/moon scaling, horizon fog blending, clear water, and clear Nether.
- **Biome Foliage & Weather (`WorldParticles` / `FlightFX`)**: Real leaf particles spawning directly beneath tree canopies (`BlockTags.LEAVES`), Nether embers/ash, desert wind dust, elytra wingtip trails, and camera lens raindrops.
- **BlockPop & LandDust**: Smooth block placement animations, colored break motes, and landing dust/water splashes.

### Liquid Glass HUD & Menu Redesign
- **ClickGUI (`Right Shift`) & Visual HUD Editor**: Drag-and-drop HUD layout, scroll-to-scale (`0.10x – 2.50x`), right-click to toggle individual widgets, per-element toggles inside modules.
- **Dynamic Island & Media HUD**: Clock, FPS, ping, combat tracker, notifications, and live Windows media display (album art + track title + in-chat playback controls).
- **CleanMenus**: Redesigned glass chat backdrop, nick mention highlight (`★`), spam collapse `[xN]`, optional container background blur, and themed connection/world-loading screens.
- **Additional HUDs**: `TargetHUD`, `Keystrokes`, `CoordsHUD`, `PotionsHUD`, `ArmorHUD`, `CustomHotbar`, `CustomTooltip` (with Shulker preview), dynamic `Crosshair`, `MiniTotem` (corner pop animation), `ShieldHud`, `DepthTint`.

### Camera, Weapons & 3D Cosmetics
- **GlintFX**: Custom enchant glint color (`Theme`, `Custom`, `Rainbow`), speed, intensity, and pattern scale.
- **ItemSway, CamTilt, ViewModel, SwingAnimation, SwingTrail, SmoothCamera, Zoom (`C` + Bow/Trident draw zoom), Freelook**.
- **3D Cosmetics + Custom Capes Folder**: Drop any `.png` (classic 64x32 / HD 2:1 or standard artwork) into `.minecraft/capes/` and select it in ClickGUI or via `/pups cape set <file>`. Features multi-segment cloth wave physics!

### Config System & Share Codes
- **4 Built-In Quick Presets**: `Default`, `White (FPS)`, `PvP`, `Chill` — accessible directly in the sidebar or Configs tab.
- **Full Profile Manager**: Create, overwrite, duplicate, delete, open the `config/pupsvisuals/` folder in one click, and share/import profiles using `PUPSCFG:` clipboard codes.

---

## Recommended Optimization Mods
`PupsVisuals` includes its own built-in **Optimization** module, and it pairs smoothly with major Fabric performance mods for maximum FPS:

- **Sodium** — Rewrites terrain/chunk rendering for huge GPU & FPS gains alongside `PupsVisuals`'s entity/BE/particle culling.
- **Lithium** — Optimizes tick logic, physics, and mob AI (great for singleplayer worlds).
- **FerriteCore** — Drastically reduces RAM usage.
- **ModernFix** — Faster game startup, resource loading, and memory footprint reduction.
- **ImmediatelyFast** — Batches immediate-mode HUD, GUI, and entity rendering *(if you notice any text glitch with custom TTF fonts, disable ImmediatelyFast's font atlas optimization)*.
- **C2ME** / **Noisium** — Faster multithreaded world/chunk generation and loading in singleplayer.

**Avoiding Duplicate Culling / Overlaps:**
- **EntityCulling** / **MoreCulling**: Optional, because `PupsVisuals -> Optimization` already handles entity occlusion culling, block-entity distance culling, sign text culling, and inner leaf culling. If you install them separately, disable the matching toggles in one mod so work isn't duplicated.
- **Dynamic FPS**: Optional (`Optimization -> FPS в фоне (15)` already caps unfocused FPS to 15).
- **Iris Shaders**: Compatible when no shader sky conflicts; disable `CineSky` / `CustomFog` while running external shader packs.

---

## Commands & Default Keys
- **`Right Shift`** / `/pups` / `/pupsgui` — Open ClickGUI
- `/pups cfg list | save <name> | load <name> | del <name> | export | import <name> <code> | folder`
- `/pups cape list | refresh | set <file.png>`
- `/pups clip` — Save 30s instant replay buffer (requires `ffmpeg` on PATH if using video recording)
- `/wp add <name>` / `/wp clear` — Manage waypoints

---

## Requirements & License
- **Minecraft `1.21.11`**, **Fabric Loader `>= 0.20.1`**, **Fabric API**, **Java `21+`**
- Client-side only (`environment: client`).
- Code licensed under **MIT** (`LICENSE`). Third-party fonts (Montserrat — SIL OFL 1.1) and kill-streak announcer sounds (CC-BY 3.0) are attributed in `THIRD-PARTY-LICENSES.md`.
