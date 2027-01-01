# Stitch Maze

A maze game in first person with JavaFX 3D, with Java 27 and JavaFX 27: find the hoard in a dark maze and bring it
back to the entrance before the torch burns out.

## Build

- Maven Wrapper on JDK 27 (`JAVA_HOME`); compiling, tests, `exec:exec`, jlink and jpackage use the
  JDK 27 toolchain from `~/.m2/toolchains.xml`.
- `mvnw verify`: compiles with `-Xlint:all -Werror`, runs Checkstyle (also on test code), all tests, and javadoc with
  doclint on the main code (every public and protected element needs a complete doc comment).
- `mvnw compile exec:exec`: starts the application.
- `mvnw -Ppackage package`: runtime image `target/image`, application folder `target/dist` and a ZIP of it.
- Project-specific values go into the POM's "Project" properties. All plugin and library versions are pinned as
  properties; check for updates with `mvnw versions:display-plugin-updates versions:display-property-updates`.

## Rules

- Never start the application without asking first: it opens a window on the user's PC.
- Run `mvnw verify` before every commit and commit only if it passes. Then review the diff for leftovers (debug
  output, commented-out code, missing tests).
- Code, identifiers, Javadoc and all documentation are in English.
- Documentation describes the current state briefly: no history, no user manual, nothing the code already says.
- Doc comments are Markdown only (`///`, JEP 467); never write `/** */`.
- Local variables use `var` wherever the type stays exactly the same (not with `null`, lambdas, array initializers,
  numeric widening or boxing).
- `final` wherever possible: local and pattern variables, parameters and catch parameters that are not reassigned. Every instance
  field is accessed with `this.` (Checkstyle enforces both).
- `Main` in the root package only launches the application; the JavaFX application class is `<Name>App`.
- Settings are stored with `java.util.prefs` under the node `name/ulbricht/<artifactId>`; tests use the in-memory
  preferences factory.
- Text files follow `.editorconfig`.

## Game design

- The rules follow the 1982 maze game Mazogs as closely as possible; the look, the names, the creatures and the
  levels are our own.
- The numbers of the rules are constants in `Game`, `Trail` and `Difficulty`; change them there.
- There is no minimap: it would make the overview, which costs moves, worthless.
- Every action works with the keyboard and with the mouse, and the help lists every key.
- Choices of the player (difficulty, sounds, music) are kept in the preferences.

## Project specifics

- Packages `model` and `sound` do not know JavaFX; keep it that way. `sound` plays the WAV files
  `sounds/<sound>-<variant>.wav` (mono, 16 bit, 44.1 kHz) and the music `music/dungeon.wav` (mono, 16 bit,
  22.05 kHz to keep it small) with Java Sound; without a sound device `SoundPlayer` stays silent.
  `GameView(long)` is silent, at normal difficulty and keeps no settings, for snapshots.
- JavaFX takes only a few point lights into account. The torch comes first in the scene, and there are only two
  more (hoard and entrance); anything else that glows uses a self-illuminated picture, not a light.
- `Maze` is immutable; `MazeGenerator` creates it from a seed and a size in rooms (a maze of n rooms per side has
  2n + 1 blocks per side). Same seed, same maze.
- World coordinates: a block is one unit, `y` points down (floor at 0, ceiling at `-WALL_HEIGHT`), the map's east is
  `+x` and the map's north is `+z`, so that the view is no mirror image of the map. `MazeGeometry` holds this mapping.
- `Game` holds the rules of one game, without JavaFX; `GameView` reports every step of the `Walker` to it.
- `Walker` changes the pose at once and lets an animator show the movement; a command during an animation is kept
  and run after it. It needs no JavaFX, so tests replace the animator.
- The pictures and sounds in the resources are finished assets; their sources are not part of the project. Sprites:
  `sprites/<figure>.png` and `sprites/<figure>-glow.png` (the parts that shine by themselves, same size, shown on
  top). Textures: `textures/<surface>.jpg` and `textures/<surface>-normal.jpg` (1024 × 1024, normal map in OpenGL
  convention); `Surface` loads them once and tints them to match in the torch light. A replacement keeps the
  format, and a new asset gets its source and license in the README.
- The meshes have explicit normals and no face culling, so the order of the corners does not matter.
- Every text exists in English (`messages.properties`) and German (`messages_de.properties`).
- Tests need no display: JavaFX runs on its headless platform (`test.jvm.options`); keep it that way. That platform
  cannot draw 3D.
- Look at the 3D view without opening a window, on the real graphics pipeline: `mvnw test -Dtest=GameViewSnapshot
  -Dsnapshot=target/snapshot.png "-Dtest.jvm.options=--add-reads name.ulbricht.stitchmaze=java.desktop"`, optionally
  with `-Dsnapshot.moves=WWD` (`W` forward, `S` back, `A` left, `D` right; `H` and `E` walk the shortest way until
  the hoard or the entrance is two blocks ahead, `C` and `B` likewise to the nearest waiting creature or blade, `P`
  visits the nearest prisoner, `O` shows the overview, `I` the help, `N` the choice for a new maze;
  `-Dsnapshot.seed=1` takes another maze, `-Dsnapshot.width=1368 -Dsnapshot.height=912` another size). After a
  visible change, render `docs/screenshot.png` again with `-Dsnapshot.moves=C`.
- Never edit the PNG/ICO/ICNS icons by hand: they are the ball of yarn of the logo (`tools/icon.png`), scaled by
  `tools/IconGenerator.java`. Change the picture or the generator, run `java tools/IconGenerator.java` and commit
  its output.
