# Open-source code reused by HÉCATE PET

## KinetiFrame rigging mathematics

HÉCATE PET now includes adapted, platform-neutral Kotlin code from [DonnC/KinetiFrame](https://github.com/DonnC/kinetiframe):

- `Point2`: 2D coordinate primitive
- `Fabrik`: bounded multi-segment inverse-kinematics solver
- `BendLimits` and `BendSide`: joint constraints
- `TwoBoneIk`: analytic two-segment limb solver

**Pinned upstream commit:** `116aa999ae4412480e2c1d7c876ce9175c84c640`  
**Upstream license at that commit:** Apache-2.0  
**Upstream notice:** KinetiFrame contributors; copied notice and complete license are retained in `third_party/licenses/`.

The source files were adapted to the package `com.hecate.pet.domain.rigging`. The two-bone helper exposes the bend direction as an integer sign for simpler game-side use. No KinetiFrame runtime dependency was added.

## Tests

`CreatureRiggingSolverTest.kt` covers reachable and unreachable chains, preserved segment lengths, stable bend side, and invalid input rejection. The normal Android unit-test workflow runs these tests.

## Integration boundary

The solver is now available to the game domain, but it is **not yet connected to creature portraits or battle animation**. The next visual step is to map creature body parts to skeleton joints, create idle/attack/hurt/death pose tracks, and render them with the locally imported CC0 sprite parts. Until that is done, existing vector portraits remain the visible fallback.

## Other engines reviewed, not copied

- [libGDX](https://libgdx.com/) — Apache-2.0, mature Android and cross-platform rendering framework. Replacing the current Compose renderer would be a larger architecture migration.
- [LittleKt](https://littlekt.com/) — Apache-2.0 Kotlin 2D framework; its WebGPU-first direction is not a direct drop-in for this Android app.
- [Kubriko](https://github.com/pandulapeter/kubriko) — Compose Multiplatform 2D engine under MPL-2.0; adopting it would require a renderer migration and file-level license review.
- [Star2D](https://github.com/star4droid/Star2D) — Apache-2.0 Android game editor/engine, useful as a reference but not a compatible library to drop into this existing app.

No commercial game's proprietary source, artwork, characters, maps, music, or branding has been copied.
