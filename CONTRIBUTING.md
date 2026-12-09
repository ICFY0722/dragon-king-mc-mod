# Contributing

Use a Java 17 JDK. The Gradle wrapper downloads the pinned Gradle distribution, and Fabric Loom obtains the Minecraft development dependencies.

Run the full build and smoke tests before opening a pull request.

```sh
./gradlew clean check build --no-daemon
```

```powershell
.\gradlew.bat clean check build --no-daemon
```

`check` runs the camera corridor and Douluo world generation smoke tests. The release JAR and source archive are written to `build/libs/`. For in-game testing, run `./gradlew runClient` or `.\gradlew.bat runClient`.

Use the issue forms for bugs and feature requests. In a pull request, explain the change, link the relevant issue if one exists, and include the checks you ran. Provide the source, author, and license for any new assets so their redistribution terms can be verified. Report security concerns through the [security policy](SECURITY.md).
