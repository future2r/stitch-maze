# Stitch Maze

<p align="center">
  <img src="src/main/resources/name/ulbricht/stitchmaze/sprites/logo.png" alt="Stitch Maze" width="360">
</p>

A maze game in first person, with Java 27 and JavaFX 3D: find the hoard in a dark maze and bring it back to the
entrance before your torch burns out.

![Stitch Maze: an angry crocheted teddy bear waits in a woolly corridor, in the light of the torch](docs/screenshot.png)

The game is at an early stage. What works so far:

- Random mazes, with a few loops to escape around.
- A chest of gold waits at the far end of the maze: step onto it to take it, and carry it back to the shaft of
  daylight at the entrance.
- A crocheted look: walls of woolly stone blocks, a floor of knitted planks, a ceiling with yarn beams, and
  crocheted figures.
- You see your hands: the torch, a blade or the hoard you carry, swaying with each step.
- A flickering torch in your hand that lights the way and leaves the distance in the dark. Every step burns it
  down, its flame shrinks and the bar at the top runs out: when it goes out, the game is lost.
- Smooth movement block by block and in quarter turns; quick key presses are carried out one after the other.
- Skeletons of prisoners in niches of the walls, their eye sockets glowing green: step in front of one, and a
  glowing trail of balls of yarn shows the way to the hoard, or with the hoard back to the entrance, for a few
  seconds.
- An overview: the camera rises above you and shows the surroundings from above, at the price of some moves.
- Angry teddy bears with glowing red eyes: some wait, some roam the maze. Meet one, and you fight in a short
  scene: with a blade in your hand you win for sure, though the blade breaks; bare-handed it is a toss-up, and
  losing ends the game. Blades lie in the maze, or you buy one for half of your moves; you cannot carry one
  together with the hoard.
- Three levels of difficulty: the harder, the larger the maze, the more bears roam and scent you from afar, and
  the less the overview shows.
- Sounds of steps, the crackling torch, the gold, fights, growling creatures and more.
- Quiet background music, switched on and off apart from the sounds.
- Full screen with F11.
- Playable with the mouse alone: crocheted keys for moving, switches and a crocheted mouse pointer.
- Texts in English and German (by the language of the system).

## Usage

| Key | Effect |
| --- | --- |
| W, ↑ | One block forward |
| S, ↓ | One block back |
| A, ← | Quarter turn to the left |
| D, → | Quarter turn to the right |
| Space | Overview, costs some moves (shown beside the map button at the top right, which starts it too) |
| B | Buy a blade for half of the moves left (also the blade button at the top right) |
| 1, 2, 3 | Easy, normal or hard: starts a new maze; the game remembers the choice |
| T | Sounds on or off (remembered) |
| M | Music on or off (remembered) |
| F11 | Full screen on or off (Esc leaves it too) |
| N | New maze |
| F1 | Help with all keys (also the question mark at the top right) |

The game can also be played with the mouse alone, with a crocheted pointer: the keys at the bottom in the middle move
and turn, and the buttons at the top right show the overview, buy a blade, show the help, switch the sounds, the
music and full screen, and start a new maze.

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
([CC0](https://creativecommons.org/publicdomain/zero/1.0/)), except the prisoner's chord, which is synthesized:

| Sound | Source |
| --- | --- |
| Steps, coins, blade | [RPG Audio](https://kenney.nl/assets/rpg-audio) by Kenney |
| Winning, losing | [Music Jingles](https://kenney.nl/assets/music-jingles) by Kenney (`PIZZI10`, `PIZZI07`) |
| Crackling torch | "Fireplace Sound loop" by PagDev, OpenGameArt |
| Growl | "Silent beast growls" by pauliuw, OpenGameArt |
| Fight | "Monster snarls" by Darsycho, OpenGameArt |
| Overview | "Short wind sound" by remaxim, OpenGameArt |

The background music is [Dungeon Ambience](https://opengameart.org/content/dungeon-ambience) by yd, OpenGameArt
(CC0), converted to a mono WAV file.
