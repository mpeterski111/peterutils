# project workflow

- After completing requested changes and passing the relevant checks, commit
  and push them to GitHub automatically unless the user asks otherwise.
- Use lowercase, descriptive commit messages and group changes by feature.
  Keep unrelated local edits out of feature commits.
- Build and release Minecraft 26.2 and 26.3 only. Do not launch Minecraft.
- Keep the Gradle version, checked release JARs and release commit consistent.
  Keep only the newest JAR for each supported version in `releases`.
- Back up the installed PeterUtils JAR before replacing it in Prism. Confirm
  Minecraft is closed and use the version in `mmc-pack.json`, not the folder name.
