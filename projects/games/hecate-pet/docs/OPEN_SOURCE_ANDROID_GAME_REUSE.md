# Android open-source game reuse review

Research date: 2026-12-04.

HÉCATE PET is a Kotlin + Jetpack Compose Android game with a server-authoritative human PvP arena. Reuse must preserve this architecture rather than importing a second complete game engine or another game's identity.

## Selected for direct code adaptation

### Pixel-Fish-Tank — MIT

Repository: https://github.com/chartmann1590/Pixel-Fish-Tank  
Pinned revision: `cfd1be39799b55da500731cd020a27ad274709f7`  
Useful systems inspected: `StatDecayCalculator`, `MoodCalculator`, `FishState`, Compose creature movement, local state persistence, and six small care mini-games.

HÉCATE has adapted the needs-decay and mood-loop concept into its own companion model:
- hunger, cleanliness, rest, happiness, energy and bond
- offline decay with a 72-hour cap
- feeding, cleaning, resting, playing and affection actions
- bounded values and clock-rollback protection
- separate local persistence, independent of PvP credentials
- a care panel in the existing Refugio screen

HÉCATE does not copy the fish artwork, app UI, Firebase, ads, analytics or third-party services. The MIT license and a provenance notice are retained in `third_party/licenses/`.

## Reviewed as a feature and architecture reference

### Guardian Monsters — Apache-2.0 code; CC-BY-3.0 artwork

Repository: https://github.com/lucidtanooki/guardian_monsters  
Pinned revision reviewed: `a392c8aafa61ee2aca489d9dae16c37ee6d0091f`.

Relevant existing features include taming, Tiled maps, walkable layers, equipment/inventory, ability progression, elemental matchups, weather/time-of-day, animated encounters and 3v3 combat. HÉCATE already has its own catalogue, six islands, evolution, inventory and server-authoritative 3v3 PvP. A wholesale engine import would add libGDX and duplicate core systems. The source remains a design reference; no Guardian Monsters source or artwork is copied in this change. If any art is imported later, preserve CC-BY-3.0 creator attribution and inspect the third-party-notes directory first.

### Shattered Pixel Dungeon — GPL-3.0

Repository: https://github.com/00-Evan/shattered-pixel-dungeon

Android-ready rendering, animation, particle and map code is available, but GPL-3.0 can impose source-disclosure obligations on a combined derivative. It is not copied into HÉCATE. Use only as a study/reference unless a deliberate licensing decision is made.

### LCDPet — GPL-3.0

Repository: https://notfeelingit.today/Kris/LCDPet

A compact Kotlin virtual-pet app with care actions and local-first state. Not copied because the MIT Pixel-Fish-Tank care loop already provides a compatible starting point and avoids introducing another copyleft dependency.

### Other candidates

- [ETHERIA RPG](https://github.com/subon7dev/etheria-rpg): Kotlin/LibGDX world, quests, touch controls and effects. License must be confirmed before reuse.
- [Pixel Idle RPG](https://github.com/zy0x1337/pixel-idle-rpg): Kotlin/libGDX party progression and ECS example. License and repository availability need confirmation.
- [Awesome Android Games](https://github.com/quantavil/awesome-android-games): discovery catalogue, not a license grant.

## Integration guardrails

- Do not copy commercial game binaries, paid source, proprietary art, branded characters, music or maps.
- Check each repository's exact pinned license and bundled third-party notices before copying.
- Keep upstream copyright and license texts in `third_party/licenses/`.
- Never let local pet care alter ranked PvP stats until the server owns and validates those modifiers.
- Do not add a new game engine solely to reuse a feature that can be adapted into the current Compose architecture.
