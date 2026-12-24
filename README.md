# Stitch Maze

<p align="center">
  <img src="src/main/resources/name/ulbricht/stitchmaze/sprites/logo.png" alt="Stitch Maze" width="360">
</p>

A maze game in first person, with Java 27 and JavaFX 3D: find the hoard in a dark maze and bring it back to the
entrance before your torch burns out.

![Stitch Maze: an angry crocheted teddy bear waits in a woolly corridor, in the light of the torch](docs/screenshot.png)

## Requirements

- JDK 27, with `JAVA_HOME` pointing to it: Maven runs on it.
- An entry for this JDK in `~/.m2/toolchains.xml`: compiling, testing, running and packaging use it.

  ```xml
  <toolchains>
      <toolchain>
          <type>jdk</type>
          <provides>
              <version>27</version>
          </provides>
          <configuration>
              <jdkHome>/path/to/jdk-27</jdkHome>
          </configuration>
      </toolchain>
  </toolchains>
  ```

- A graphics card and driver that JavaFX can use for 3D.

Maven itself is provided by the Maven Wrapper.

## Build and run

| Command | Result |
|---|---|
| `./mvnw verify` | Compiles (warnings are errors), checks the code style with Checkstyle, runs the tests, checks the Javadoc for completeness |
| `./mvnw compile exec:exec` | Starts the game |
| `./mvnw -Ppackage package` | Runtime image (`target/image`), application folder (`target/dist/StitchMaze`) and its ZIP |

## License

MIT, see `LICENSE`.

The logo, the crocheted figures, the torch, the balls of yarn, the symbols and the surfaces were supplied by the
author of the game; the application icon is the ball of yarn of the logo.

The sounds are cut and mixed from sources in the public domain
([CC0](https://creativecommons.org/publicdomain/zero/1.0/)):

| Sound | Source |
| --- | --- |
| Steps, coins, blade | [RPG Audio](https://kenney.nl/assets/rpg-audio) by Kenney |
| Winning, losing | [Music Jingles](https://kenney.nl/assets/music-jingles) by Kenney (`PIZZI10`, `PIZZI07`) |
| Crackling torch | "Fireplace Sound loop" by PagDev, OpenGameArt |
| Growl | "Silent beast growls" by pauliuw, OpenGameArt |
| Fight | "Monster snarls" by Darsycho, OpenGameArt |
| Overview | "Short wind sound" by remaxim, OpenGameArt |
| Prisoner | [Sigh by the Mouth](https://bigsoundbank.com/sigh-by-the-mouth-s1405.html) by Joseph Sardin, BigSoundBank |

The background music is [Dungeon Ambience](https://opengameart.org/content/dungeon-ambience) by yd, OpenGameArt
(CC0), converted to a mono WAV file.
