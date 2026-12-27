package name.ulbricht.stitchmaze.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.value.ObservableDoubleValue;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PointLight;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import name.ulbricht.stitchmaze.model.Creature;
import name.ulbricht.stitchmaze.model.Direction;
import name.ulbricht.stitchmaze.model.Game;
import name.ulbricht.stitchmaze.model.Pose;
import name.ulbricht.stitchmaze.model.Position;
import name.ulbricht.stitchmaze.model.Prisoner;

/// Everything to be seen in the maze of a game: the maze itself, the entrance, the hoard, the prisoners, creatures and
/// blades, the trail to the goal, and the marks of the overview. Must be used on the JavaFX thread.
final class World extends Group {

    /// The heights of the figures in blocks; their widths follow from their pictures.
    private static final double HOARD_HEIGHT = 0.42;
    private static final double PRISONER_HEIGHT = 0.66;
    private static final double CREATURE_HEIGHT = 0.75;
    private static final double BLADE_HEIGHT = 0.55;
    private static final double ENTRANCE_WIDTH = 0.8;

    private static final Color HOARD_LIGHT = Color.rgb(255, 186, 80);
    private static final double HOARD_LIGHT_RANGE = 2.5;
    private static final Color ENTRANCE_LIGHT = Color.rgb(140, 170, 200);
    private static final double ENTRANCE_LIGHT_RANGE = 3;

    /// How long a creature takes for a step.
    private static final Duration CREATURE_STEP = Duration.millis(260);

    /// The marks of the overview: their colors, their size and their height above the floor, in blocks.
    private static final Color PLAYER_MARK = Color.rgb(255, 170, 70);
    private static final Color CREATURE_MARK = Color.rgb(220, 70, 110);
    private static final Color BLADE_MARK = Color.rgb(190, 210, 255);
    private static final float MARK_SIZE = 0.7f;
    private static final float MARK_LIFT = 0.01f;

    /// A creature on the screen and the block it stands on, or walks to.
    private record CreatureView(Billboard billboard, Position position) {
    }

    private final Image hoardPicture = SpriteArt.figure("hoard");
    private final Image entrancePicture = SpriteArt.entrance();
    private final Image prisonerPicture = SpriteArt.figure("prisoner");
    private final Image prisonerGlow = SpriteArt.figure("prisoner-glow");
    private final Image creaturePicture = SpriteArt.figure("creature");
    private final Image creatureGlow = SpriteArt.figure("creature-glow");
    private final Image bladePicture = SpriteArt.figure("blade");
    private final Image bladeGlow = SpriteArt.figure("blade-glow");
    private final Image playerMark = SpriteArt.arrow(PLAYER_MARK);
    private final Image hoardMark = SpriteArt.spot(SpriteArt.GOLD);
    private final Image entranceMark = SpriteArt.spot(SpriteArt.DAYLIGHT);
    private final Image creatureMark = SpriteArt.spot(CREATURE_MARK);
    private final Image bladeMark = SpriteArt.spot(BLADE_MARK);

    private final ObservableDoubleValue yaw;
    private final Trail trail = new Trail(SpriteArt.figure("yarn"));
    private final Group overviewMarks = new Group();
    private final List<Billboard> billboards = new ArrayList<>();
    private final Map<Integer, CreatureView> creatures = new HashMap<>();
    private final Map<Position, Billboard> blades = new HashMap<>();
    private Game game;
    private MazeNode maze;
    private Billboard hoard;

    /// Creates an empty world.
    ///
    /// @param yaw the angle of the camera, to which the figures turn
    World(final ObservableDoubleValue yaw) {
        this.yaw = yaw;
    }

    /// Shows a new game instead of the one before, seen from inside the maze.
    ///
    /// @param newGame the game
    void show(final Game newGame) {
        this.trail.hide();
        this.overviewMarks.getChildren().clear();
        this.billboards.forEach(Billboard::dispose);
        this.billboards.clear();
        this.creatures.clear();
        this.blades.clear();
        this.game = newGame;
        this.maze = new MazeNode(newGame.maze(), newGame.prisoners());

        // the sprites and marks come last, so that the maze behind them is drawn before their transparent parts
        getChildren().setAll(this.maze, this.trail, this.overviewMarks);
        addEntrance();
        addHoard();
        newGame.prisoners().forEach(this::addPrisoner);
        updateCreatures(false);
        updateBlades();
    }

    /// Brings the creatures and the blades in line with the game.
    ///
    /// @param animated whether the creatures walk to their new blocks, instead of being there at once
    void update(final boolean animated) {
        updateCreatures(animated);
        updateBlades();
    }

    private void addEntrance() {
        final var entrance = Billboard.glowing(this.entrancePicture, ENTRANCE_WIDTH, MazeGeometry.WALL_HEIGHT);
        entrance.standOn(this.game.maze().entrance(), this.yaw);
        entrance.addLight(light(ENTRANCE_LIGHT, ENTRANCE_LIGHT_RANGE), MazeGeometry.WALL_HEIGHT * 0.8);
        add(entrance);
    }

    private void addHoard() {
        this.hoard = Billboard.lit(this.hoardPicture, HOARD_HEIGHT);
        this.hoard.standOn(this.game.hoard(), this.yaw);
        this.hoard.addLight(light(HOARD_LIGHT, HOARD_LIGHT_RANGE), HOARD_HEIGHT * 0.6);
        add(this.hoard);
    }

    /// Removes the hoard, once the player has picked it up.
    void removeHoard() {
        remove(this.hoard);
        this.hoard = null;
    }

    /// Puts a prisoner into the niche, with eye sockets that glow green. They shine by themselves instead of
    /// being a light: JavaFX takes only a few point lights into account, and the torch must not lose out.
    private void addPrisoner(final Prisoner prisoner) {
        final var figure = Billboard.lit(this.prisonerPicture, PRISONER_HEIGHT);
        figure.addGlow(this.prisonerGlow);
        final var spot = MazeGeometry.inNiche(prisoner, MazeGeometry.NICHE_DEPTH * 0.6);
        figure.setTranslateX(spot[0]);
        figure.setTranslateY(-MazeGeometry.NICHE_BOTTOM * MazeGeometry.WALL_HEIGHT);
        figure.setTranslateZ(spot[1]);
        // it faces the player who looks at the niche
        figure.turnTo(MazeGeometry.yaw(prisoner.niche()));
        add(figure);
    }

    /// Brings the creatures in line with the game: new ones appear, moved ones walk to their new block, and slain
    /// ones vanish.
    private void updateCreatures(final boolean animated) {
        for (final var creature : this.game.creatures()) {
            final var shown = this.creatures.get(creature.id());
            final Billboard billboard;
            if (shown == null) {
                billboard = addFigure(this.creaturePicture, this.creatureGlow, CREATURE_HEIGHT, creature.position());
            } else {
                billboard = shown.billboard();
                if (!shown.position().equals(creature.position())) {
                    walk(billboard, creature.position(), animated);
                }
            }
            this.creatures.put(creature.id(), new CreatureView(billboard, creature.position()));
        }
        final var alive = this.game.creatures().stream().map(Creature::id).collect(Collectors.toSet());
        for (final var id : List.copyOf(this.creatures.keySet())) {
            if (!alive.contains(id)) {
                remove(this.creatures.remove(id).billboard());
            }
        }
    }

    private static void walk(final Billboard billboard, final Position target, final boolean animated) {
        final var x = MazeGeometry.centerX(target);
        final var z = MazeGeometry.centerZ(target);
        if (animated) {
            new Timeline(new KeyFrame(CREATURE_STEP,
                    new KeyValue(billboard.translateXProperty(), x, Interpolator.EASE_BOTH),
                    new KeyValue(billboard.translateZProperty(), z, Interpolator.EASE_BOTH))).play();
        } else {
            billboard.setTranslateX(x);
            billboard.setTranslateZ(z);
        }
    }

    private void updateBlades() {
        final var lying = this.game.blades();
        for (final var block : lying) {
            this.blades.computeIfAbsent(block,
                    _ -> addFigure(this.bladePicture, this.bladeGlow, BLADE_HEIGHT, block));
        }
        for (final var block : List.copyOf(this.blades.keySet())) {
            if (!lying.contains(block)) {
                remove(this.blades.remove(block));
            }
        }
    }

    /// Adds a figure with glowing parts that stands on a block.
    private Billboard addFigure(final Image picture, final Image glow, final double height, final Position block) {
        final var billboard = Billboard.lit(picture, height);
        billboard.addGlow(glow);
        billboard.standOn(block, this.yaw);
        add(billboard);
        return billboard;
    }

    private void add(final Billboard billboard) {
        this.billboards.add(billboard);
        getChildren().add(billboard);
    }

    private void remove(final Billboard billboard) {
        billboard.dispose();
        this.billboards.remove(billboard);
        getChildren().remove(billboard);
    }

    private static PointLight light(final Color color, final double range) {
        final var light = new PointLight(color);
        light.setLinearAttenuation(0.5);
        light.setQuadraticAttenuation(1.5);
        light.setMaxRange(range);
        return light;
    }

    /// Shows the trail from the player to the goal.
    void showTrail() {
        this.trail.show(this.game.position(), this.game.wayToGoal());
    }

    /// Removes the trail at once.
    void hideTrail() {
        this.trail.hide();
    }

    /// Shows the maze from above: the tops of the walls instead of the ceiling, and marks for the player, the
    /// blades, the creatures, the entrance and, until it is picked up, the hoard.
    ///
    /// @param player where the player stands
    void showFromAbove(final Pose player) {
        this.maze.setFromAbove(true);
        final var up = player.facing();
        final var marks = new ArrayList<Node>();
        marks.add(mark(this.entranceMark, this.game.maze().entrance(), up));
        if (!this.game.hasHoard()) {
            marks.add(mark(this.hoardMark, this.game.hoard(), up));
        }
        for (final var blade : this.game.blades()) {
            marks.add(mark(this.bladeMark, blade, up));
        }
        for (final var creature : this.game.creatures()) {
            marks.add(mark(this.creatureMark, creature.position(), up));
        }
        marks.add(mark(this.playerMark, player.position(), up));
        this.overviewMarks.getChildren().setAll(marks);
    }

    private static Node mark(final Image picture, final Position position, final Direction up) {
        return MazeNode.meshView(List.of(MazeGeometry.floorMark(position, up, MARK_SIZE, MARK_LIFT)),
                Billboard.glowingMaterial(picture));
    }

    /// Shows the maze from inside again, without marks.
    void showFromInside() {
        this.maze.setFromAbove(false);
        this.overviewMarks.getChildren().clear();
    }
}
