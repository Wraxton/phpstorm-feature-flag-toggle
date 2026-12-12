# Feature Flag Toggle

PhpStorm plugin. Click the flag beside a PHP feature flag to cycle it `true` → `false` → condition → `true`.

![Clicking the gutter flags cycles each feature flag between true, false and its condition](docs/demo.gif)

## Use

- Green flag is `true`, red is `false`, amber is a condition. Hover the flag to see what a click will set.
- Cycling back to a condition restores that flag's own condition. A flag that never had one gets the most common condition in its file.
- Each click is one undo step.

## Flag files

Settings > Tools > Feature Flag Toggle. One per line, matched against the end of the file path. `*` matches any name:

```
config/features.php
modules/*/features.php
```

Settings are per user and project, stored in `.idea/workspace.xml`.

## Install

Requires PhpStorm 2026.2 or newer.

1. Settings > Plugins > ⚙ > Manage Plugin Repositories, add
   `https://github.com/Wraxton/phpstorm-feature-flag-toggle/releases/latest/download/updatePlugins.xml`
2. Install Feature Flag Toggle from the Marketplace tab. No restart needed.

PhpStorm then offers updates like any other plugin. Alternatively, install a zip from
[Releases](https://github.com/Wraxton/phpstorm-feature-flag-toggle/releases) with Install Plugin from Disk, without updates.

## Build

Compiles against the local PhpStorm (`platformLocalPath` in `gradle.properties`) using its bundled Java:

```sh
export JAVA_HOME=/Applications/PhpStorm.app/Contents/jbr/Contents/Home
./gradlew test buildPlugin verifyPlugin
```

PhpStorm installed elsewhere, e.g. by Toolbox: point `JAVA_HOME` at its `jbr` and add `-PplatformLocalPath=/path/to/PhpStorm.app`.

JetBrains doesn't publish test frameworks for PhpStorm builds, so `testFrameworkVersion` pins the nearest
[IntelliJ build](https://www.jetbrains.com/intellij-repository/releases/com/jetbrains/intellij/platform/test-framework/maven-metadata.xml).
Update it if tests stop resolving after a PhpStorm upgrade.

## Release

Bump `version` in `gradle.properties`, commit, then run `./release.sh`. It tests, builds, pushes and publishes a
GitHub release with the zip and `updatePlugins.xml`.
