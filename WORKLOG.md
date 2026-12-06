# PeterUtils Work Log

This file records the changes made during development and the reason for each change.

## 2026-12-06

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
- See audit/review-2026-12-06.txt for coverage and limitations.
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
