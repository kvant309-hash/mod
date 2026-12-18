# Building Granatomet

This project targets Minecraft 1.20.1, Forge 47.2.0, Java 17, GeckoLib 4.4.9, and Gradle 8.10.2.

If your local project has the Gradle wrapper, run from the project folder:

```bat
gradlew.bat build
```

If you downloaded the repository archive and it does not contain the wrapper, install Gradle 8.10.2 and run:

```bat
gradle build --no-daemon
```

The distributable mod jar is written to `build/libs/`.
