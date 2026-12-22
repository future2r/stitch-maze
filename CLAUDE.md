# Stitch Maze

A maze game in first person with JavaFX 3D, with Java 27 and JavaFX 27: find the hoard in a dark maze and bring it
back to the entrance before the torch burns out. Features and usage: `README.md`.

## Build

- Maven Wrapper (Maven 3.10.3) on JDK 27 (`JAVA_HOME`); compiling, tests, `exec:exec`, jlink and jpackage use the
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
- Doc comments are Markdown only (`///`, JEP 467); never write `/** */`.
- Local variables use `var` wherever the type stays exactly the same (not with `null`, lambdas, array initializers,
  numeric widening or boxing).
- `final` wherever possible: local variables, parameters and catch parameters that are not reassigned. Every instance
  field is accessed with `this.` (Checkstyle enforces both).
- `Main` in the root package only launches the application; the JavaFX application class is `<Name>App`.
- Settings are stored with `java.util.prefs` under the node `name/ulbricht/<artifactId>`; tests use the in-memory
  preferences factory.
- Text files follow `.editorconfig`.

## Game design

The rules follow the 1982 maze game Mazogs as closely as possible; the look, the names, the creatures and the levels
are our own. Done so far:

- Move budget: four times the shortest way from the entrance to the hoard (`Game.MOVE_FACTOR`). Every step costs a
  move, turning is free; at zero the game is lost, unless that last step brought the hoard out. The torch shows the
  budget: the fewer moves are left, the weaker and shorter its light.
- Hoard: it lies on the block farthest from the entrance; stepping onto it picks it up, stepping onto the entrance
  with it wins.
- Prisoners (`Game.PRISONERS`, apart by `Game.PRISONER_SPACING`) sit behind bars in niches of inner walls. Stepping
  in front of one lays a glowing trail of balls of yarn along the shortest way to the current goal, the hoard or,
  with it, the entrance; it fades after `Trail.DURATION`.
- Overview (space bar or the map button): the camera rises above the player and looks down for a few seconds, the
  ceiling swapped for the tops of the walls, with marks for the player, the entrance, the hoard, the blades and the
  creatures. It shows only the surroundings and costs `Game.OVERVIEW_COST_SHARE` of the budget; it is refused when it
  would leave no move. There is no minimap, since it would make the overview worthless.
- Creatures (`Game.CREATURES`, angry teddy bears with glowing red eyes) stand on passages at least
  `Game.CREATURE_SAFE_DISTANCE` steps from the entrance. The wandering ones move in step with the player's steps
  (with `Game.WANDER_CHANCE`), never onto the entrance or the hoard. Meeting one, by stepping onto it or by it
  stepping onto the player, starts a fight: with a blade the player always wins and the blade breaks; without,
  `Game.FIGHT_WIN_CHANCE` decides, and losing ends the game. A slain creature is gone.
- Blades (`Game.BLADES`) lie in the maze; stepping onto one picks it up if the player has none and does not carry
  the hoard. Picking up the hoard leaves the blade on its block. A blade can also be bought (`B` or the blade button)
  for half of the moves left, on the same terms.
- Difficulty (`Difficulty`, keys `1` to `3`, kept in the preferences like the sound switch) sets the size of the
  maze (`rooms`), the share of wandering creatures (none, half, all), how far a wandering creature scents the
  player and then comes for it instead of wandering at random (`scentDistance`), and how high the overview looks
  down from (`overviewHeight`): the harder, the larger the maze and the less the overview shows.
- The look is crocheted: the hoard (a chest), the prisoners (skeletons with glowing eye sockets), the creatures and
  the blades are billboard sprites, and walls, floor and ceiling are crocheted textures. The entrance (a shaft of
  daylight) and the marks on the floor are drawn in code.
- `Hands` shows what the player holds: the torch at the bottom left (`HeldTorch`, its flame a picture of its own
  that sways with the light and shrinks as the torch burns down), a carried blade or the hoard at the bottom right;
  they dip with every step, and the blade strikes in a fight. `FightScene` shows a fight: the creature leaps at the
  player and tumbles away, or the view flashes red.
- `StatusBar` shows the moves left, a bar for the torch and the goal; at the top right are buttons for the overview
  and for buying a blade (each with its cost) and the help (`HelpPanel`, also `F1`), which lists the keys.
- Everything works with the mouse too: crocheted keys for moving at the bottom in the middle, and at the top right,
  below the buttons, switches for the sounds, the music and full screen and a key for a new maze. The mouse
  pointer is crocheted as well (`sprites/cursor.png`, its tip in `GameView.CURSOR_TIP_X` and `CURSOR_TIP_Y`).
- Sounds from WAV files: steps, the crackling torch, the hoard, the prisoner, the overview, a blade, a fight, a
  growl when a creature comes near, winning and losing. `T` mutes them. Quiet background music
  (`music/dungeon.wav`, mono, 16 bit, 22.05 kHz to keep it small) loops apart from them and is switched with `M`;
  both switches are kept in the preferences. `F11` switches to full screen.
- The end of a game shows a crocheted trophy for a win and a skull for a loss above the message.
- The crocheted logo (`sprites/logo.png`) shows for a moment at the start and heads the help.

## Project specifics

- Packages `model` and `sound` do not know JavaFX; keep it that way. `sound` plays the WAV files
  `sounds/<sound>-<variant>.wav` (mono, 16 bit, 44.1 kHz) with Java Sound; without a sound device `SoundPlayer`
  stays silent. `GameView(long)` is silent, at normal difficulty and keeps no settings, for snapshots.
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
  visits the nearest prisoner, `O` shows the overview, `I` the help; `-Dsnapshot.seed=1` takes another maze). After a
  visible change, render `docs/screenshot.png` again with `-Dsnapshot.moves=C`.
- Never edit the PNG/ICO/ICNS icons by hand: they are the ball of yarn of the logo (`tools/icon.png`), scaled by
  `tools/IconGenerator.java`. Change the picture or the generator, run `java tools/IconGenerator.java` and commit
  its output.
