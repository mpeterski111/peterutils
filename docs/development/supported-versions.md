# supported Minecraft versions

As of December 8, 2026, PeterUtils builds and releases target **26.2 and 26.3**.
Minecraft 26.1.2 support has ended at the user's request. Do not build or release
26.1.2 artifacts for future changes. Historical review notes retain their original
validation results.

Use `tools/build-supported.ps1` to build both supported targets. Gradle rejects
unsupported `minecraft_version` values. The local `releases` folder should contain
only the latest JAR for each of the two supported versions.

Prism's instance named `Skyblock 26.1.2` currently runs Minecraft **26.2**. Choose
the JAR from `mmc-pack.json`, rather than the instance folder's name.
