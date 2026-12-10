# PeterUtils Work Log

This file records the changes made during development and the reason for each change.

## 2026-12-07

- 1.0.71: added Fullbright with a keybind, corner notification and saved settings. Added Render and grouped Fullbright, Star Mob ESP, Room Highlights, Dungeon Highlights, Freelook and Hide Tooltip there. Uses the shared lightmap extractor on all supported versions without changing gamma or applying a potion effect.
- 1.0.70: replaced the Noamm-style pulse engine with the full Quoi v1.6.0 autoclicker feature set: dual click loops, independent hold binds/modifiers/CPS, favourite item lists and commands, swap/sneak controls, Dungeon Breaker filtering, menu rearming and continuous mining.
- All 24 checks and builds passed on 26.1.2, 26.2 and 26.3. Updated releases and installed 26.2 in Prism while Minecraft was closed; verified metadata/checksums. No game launch, commit or push. Gameplay still needs live testing.

## 2026-12-06

- 1.0.69: tried Noamm's press/queue/release click sequence, restoring the physical held state afterward to preserve mining. Retained native mouse polling and the mining miss-delay fix.
- 1.0.68: reviewed public 26.2 clickers, replaced queued attack clicks with a vanilla startAttack invoker, polled GLFW/SDL mouse state directly and cleared air-swing delay before held mining. Live cycling still needs verification.
- 1.0.67: slightly enlarged corner notifications with native-size pixel-aligned text, a subtle border, a tinted status badge and consistent spacing.
- 1.0.66: made mouse press/release events authoritative for autoclicking and mining, with held input always required. Reduced corner notification scale, padding, width and margins. See docs/review/autoclicker-and-notifications-1.0.66.txt.
- 1.0.64: rebuilt the autoclicker with held-input mining, trigger/hold controls, block delay/whitelist, decimal CPS, jitter and item limits. Added menu ctrl+a/c/x/v for text, search and numbers.
- All 24 checks passed for 26.1.2, 26.2 and 26.3; all three release JARs were updated and verified. See docs/review/autoclicker-and-paste-1.0.64.txt. Gameplay was not launched and no code was committed or pushed.
- Local bug pass: fixed legacy autoclicker/CPS migration, slot-binding disabled-state and config validation, FastLeap invalid patterns/missing settings, and M4's obsolete dungeon-entry hook.
- Replaced keybind toggle chat messages with two-second right-edge notifications, with replacement/expiry/disconnect checks.
- All 23 checks passed on 26.1.2, 26.2 and 26.3. See docs/review/local-feature-checks-2026-12-06.txt for coverage and remaining live-test limits. No commit, push, game launch or Prism installation was performed.
- Local IntelliJ cleanup: grouped compatibility sources under src/compat, documentation under docs, and build helpers under gradle/tools. Unrelated extras were archived locally.
- Removed unused imports, obsolete porting notes and repeated blank lines; expanded compressed Simon Says code and shortened startup comments without changing execution.
- All 16 checks passed for each supported Minecraft version. All 212 runtime classes per version matched the prior release after normalizing debug metadata and stack-map encoding.
- This local cleanup was not staged, committed or pushed.
- Scoped historical commit messages by feature and split the old combined timing commit into FastLeap, dragon, relic and shared-hook changes.
- Changed version counting to use the original 22-commit baseline count instead of a commit hash, with a guard against shallow history.
- Rebuilt 1.0.63 after the scoped-history update. All 16 checks passed for each of 26.1.2, 26.2 and 26.3, and release metadata was verified without launching Minecraft.
- Reviewed the tracked-file inventory and all 73 original main-branch commits.
- Made historical messages lowercase while preserving authorship, dates and file trees.
- Fixed a teammate's device completion clearing the local Simon Says start time.
- Fixed M4 Macro and Hide Tooltip toggling after closing chat with their keys held.
- Added a kick-list save fallback for file systems without atomic moves.
- Repaired the version baseline after the history rewrite and stopped tracking local build output/backups.
- Added bytecode checks for every registered mixin, packaged resource checks and toggle-key regression checks.
- See docs/review/review-2026-12-06.txt for coverage and limitations.
- Built 1.0.58 for Minecraft 26.1.2, 26.2 and 26.3. All 16 check tasks passed on each version, including all 36 mixin targets and packaged assets. Minecraft was not launched.
- Verified each release JAR's embedded version and Minecraft dependency. Kept only the newest JAR per version in releases; previous JARs remain in local backups.

## 2026-12-05

- Added persistent room highlights and outline-only dungeon waypoints with `/highlight` and `/dhighlight`, including boss rooms and hiding highlights around the camera.
- Added Star Mob ESP without vanilla glowing, Warp Cooldown, and Etherwarp Fix for nearby workstation interactions.
- Combined dragon health and spawn timers under M7 Dragons, with packet timing checks and version-specific rendering.
- Updated relic timing, Simon Says sequence handling, and mask/pet proc counting when cooldowns expire.
- Improved HUD selection hints and module controls, moved Party Kick to Dungeon and CPS Counter to Cosmetics, and updated chat cursor suppression.
- Included the current 1.0.48 release JARs for Minecraft 26.1.2, 26.2, and 26.3.
- Rebuilt all three versions and ran every existing Gradle check successfully before committing. Minecraft was not launched.
- Kept local caches, runtime data, backups, and third-party security audit output out of this update.

## 2026-11-28

### Noamm Dragon Timers

- Replaced legacy dragon options with Noamm's Dragon Timer, Timer Style
  (Milliseconds/Seconds/Ticks), Timer Symbol and movable HUD controls.
- Reset old dragon configuration only; default to a centered HUD at 40% screen
  height, scale 3, milliseconds and symbols enabled, without a background.
- Added Noamm's world countdown labels and exact per-dragon spawn boxes.
- Observe tick fallback timing on network receipt instead of client processing.
- Observe entity spawn packets before loading and identify phase five directly
  from floor-seven location packets and boss bounds, independent of FastLeap.
- Added real Minecraft packet checks alongside countdown/location/format checks.
- All builds and checks passed on 26.1.2, 26.2 and 26.3. Installed the tested
  26.1.2 JAR in Prism's Skyblock 26.1.2 instance and reset its dragon settings.
- Removed both prior PeterUtils copies from that instance's mods folder by
  archiving them under workspace backups after automatic review blocked deletion.

## 2026-11-24

### Dragon Timers

- Adapted NoammAddons' fixed 100-server-tick spawn countdown and particle checks.
- Removed automatic calibration and the configurable spawn delay.
- Milliseconds now advance in 50ms steps; seconds use one decimal place.
- Hide the HUD countdown at zero and retain a 20-tick internal spawn grace period.
- Added Noamm's pingless-world packet-burst fallback with game-time correction,
  scoped to dragon timers. Worlds that have sent a valid ping continue using pings.
- Kept the existing PeterUtils HUD positioning, scale, and background controls.
- Builds and all regression checks passed for 26.1.2, 26.2, and 26.3.

## 2026-09-24

### Lights Helper

- Activated lever hiding from Maxor's first boss dialogue instead of waiting for Goldor.
- Kept the helper active through Maxor, Storm, and Goldor until the Core opens.
- Redirected wall-face clicks to the attached highlighted lever when Minecraft misses the lever's thin hitbox.

### AutoSS

- Smoothed visible rotations by spreading short movements over more ticks with cosine easing.
- Added No Rotate mode for clicking without moving the local camera.
- Added Others See Turn so No Rotate can optionally send server-side rotations.
- Rebuilt Auto Start from NoammAddons' implementation:
  - Starts only when aiming at the start button during Goldor's opening dialogue.
  - Uses configurable Start Clicks and Start Delay values.
  - Defaults to three clicks spaced three client ticks apart.
- Added regular triggerbot behavior through the existing settings: Rotations off and No Rotate off.
- Fixed the first-button camera lock by directly interacting with the known button after a visible rotation completes.

### Invincibility Timers

- Added Spirit Mask, Bonzo's Mask, and Phoenix Pet timers based on Odin's timings and activation messages.
- Added custom mask and pet icons without Odin's purple equipped-mask line.
- Added individual visibility settings and a Show Ready setting.
- Changed countdowns to two decimal places.
- Added Spirit, Bonzo, and Phoenix proc alerts.
- Replaced fading vanilla titles with immediate, fixed-opacity text shown for two seconds.
- Enlarged proc alert text to 3x scale and centered it on the screen by default.
- Fixed a startup crash caused by attempting to modify an immutable GameProfile property map.

### FastLeap

- Added a Chat Message setting.
- When enabled, a successful target selection displays `PA> Fastleaping to IGN`.
- When disabled, FastLeap operates without that confirmation message.

### Autoclicker

- Fixed the toggle key activating after closing chat while the key was still held.
- Toggle key state is now tracked while any GUI or text-entry screen is open.

### Validation

- Gradle builds and AutoSS regression checks passed after the latest changes.
