package name.ulbricht.stitchmaze.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.geometry.Dimension2D;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.ImageCursor;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.PointLight;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.util.Duration;

import name.ulbricht.stitchmaze.Messages;
import name.ulbricht.stitchmaze.model.Creature;
import name.ulbricht.stitchmaze.model.Direction;
import name.ulbricht.stitchmaze.model.Difficulty;
import name.ulbricht.stitchmaze.model.Distances;
import name.ulbricht.stitchmaze.model.Game;
import name.ulbricht.stitchmaze.model.Maze;
import name.ulbricht.stitchmaze.model.MazeGenerator;
import name.ulbricht.stitchmaze.model.Pose;
import name.ulbricht.stitchmaze.model.Position;
import name.ulbricht.stitchmaze.model.Prisoner;
import name.ulbricht.stitchmaze.sound.Sound;
import name.ulbricht.stitchmaze.sound.SoundPlayer;

/// The game: the maze seen through the player's eyes, with the status at the top left and buttons for the overview,
/// a blade and the help at the top right. The arrow keys or `W`, `A`, `S`, `D` move the player, the space bar shows
/// the overview, `B` buys a blade, `T` mutes the sounds, `M` switches the music, `F11` switches to full screen, `F1`
/// shows the help, `1` to `3` choose the difficulty of a new maze and `N` creates a new maze. The keys for moving at
/// the bottom right are in reach of the thumb on a tablet; they grow with the view.
public final class GameView extends StackPane {

    /// The highest seed chosen at random.
    private static final long MAX_SEED = 1_000_000;

    private static final Color DARKNESS = Color.BLACK;
    private static final Color AMBIENT = Color.rgb(34, 29, 24);
    private static final Color OVERVIEW_AMBIENT = Color.rgb(170, 160, 145);
    /// The height of the pictures on the buttons in pixels.
    private static final double BUTTON_HEIGHT = 40;
    /// The height of the picture above the message at the end of a game, in pixels.
    private static final double END_PICTURE_HEIGHT = 150;
    /// The height of the crocheted keys at the top right, in pixels.
    private static final double SWITCH_HEIGHT = 46;
    /// The height of the keys for moving: a share of the width or the height of the view, whichever gives less,
    /// within limits in pixels.
    private static final double PAD_WIDTH_SHARE = 0.062;
    private static final double PAD_HEIGHT_SHARE = 0.092;
    private static final double PAD_MIN_HEIGHT = 46;
    private static final double PAD_MAX_HEIGHT = 84;
    /// The gap between the keys for moving and between them and the right edge, in pixels, and their distance from
    /// the bottom as a share of their height: a thumb rests a little above the corner.
    private static final double PAD_GAP = 10;
    private static final double PAD_RIGHT = 24;
    private static final double PAD_BOTTOM_SHARE = 0.7;
    /// The space to keep around the help in the smallest view, in pixels.
    private static final double HELP_MARGIN = 10;
    /// The point of the crocheted mouse pointer that clicks, in pixels of its picture.
    private static final double CURSOR_TIP_X = 4;
    private static final double CURSOR_TIP_Y = 2;
    /// How faint a button gets when the player cannot pay for it.
    private static final double UNAVAILABLE_OPACITY = 0.45;
    private static final Color MESSAGE_BACKGROUND = Color.rgb(0, 0, 0, 0.6);
    private static final Color TORCH_MARK = Color.rgb(255, 170, 70);

    /// The heights of the figures in blocks; their widths follow from their pictures.
    private static final double HOARD_HEIGHT = 0.42;
    private static final Color HOARD_LIGHT = Color.rgb(255, 186, 80);
    private static final double HOARD_LIGHT_RANGE = 2.5;
    private static final double ENTRANCE_WIDTH = 0.8;
    private static final Color ENTRANCE_LIGHT = Color.rgb(140, 170, 200);
    private static final double ENTRANCE_LIGHT_RANGE = 3;
    private static final double PRISONER_HEIGHT = 0.66;

    private static final double CREATURE_HEIGHT = 0.75;
    private static final double BLADE_HEIGHT = 0.55;
    private static final Color CREATURE_MARK = Color.rgb(220, 70, 110);
    private static final Color BLADE_MARK = Color.rgb(190, 210, 255);

    /// How long a creature takes for a step.
    private static final Duration CREATURE_STEP = Duration.millis(260);

    /// How near a creature has to come, in steps, to be heard growling.
    private static final int GROWL_DISTANCE = 3;

    /// How long a notice stays.
    private static final Duration NOTICE_TIME = Duration.seconds(3);

    private static final float MARK_SIZE = 0.7f;
    private static final float MARK_LIFT = 0.01f;

    /// How long the camera takes to rise to the overview, and to come down again.
    private static final Duration OVERVIEW_RISE = Duration.seconds(0.9);

    /// How wide the logo is shown at the start, in pixels, how long it stays and how long it takes to fade out.
    private static final double LOGO_WIDTH = 560;
    private static final Duration LOGO_HOLD = Duration.seconds(2.2);
    private static final Duration LOGO_FADE = Duration.seconds(0.8);

    /// How long the overview stays.
    private static final Duration OVERVIEW_HOLD = Duration.seconds(2.6);

    private final Group world = new Group();
    private final ViewRig rig = new ViewRig();
    private final AmbientLight ambient = new AmbientLight(AMBIENT);
    private final StatusBar status = new StatusBar();
    private final Hands hands = new Hands(this.rig.flame());
    private final FightScene fight = new FightScene();
    private final Label messageText = new Label();
    private final HBox againButton = Buttons.text(Messages.format("game.again"), this::toggleNewMazePanel);
    private final HelpPanel help = new HelpPanel();
    private final NewMazePanel newMazePanel = new NewMazePanel(this::changeDifficulty);
    /// The picture above the message at the end of a game: a trophy for a win, a skull for a loss.
    private final ImageView endPicture = new ImageView();
    /// The end of a game: the picture, the message and the button for a new maze.
    private final VBox message = new VBox(14, this.endPicture, this.messageText, this.againButton);
    private final List<ImageView> padKeys = new ArrayList<>();
    private final Image wonPicture = SpriteArt.figure("won");
    private final Image lostPicture = SpriteArt.figure("lost");
    private final Label overviewCost = new Label();
    private final HBox overviewButton = new HBox(8);
    private final Label bladeCost = new Label();
    private final HBox bladeButton = new HBox(8);
    private final ImageView soundSwitch = new ImageView();
    private final ImageView musicSwitch = new ImageView();
    private final ImageView fullScreenSwitch = new ImageView();
    private final Image hoardPicture = SpriteArt.figure("hoard");
    private final Image entrancePicture = SpriteArt.entrance();
    private final Image prisonerPicture = SpriteArt.figure("prisoner");
    private final Image prisonerGlow = SpriteArt.figure("prisoner-glow");
    private final Image torchArrow = SpriteArt.arrow(TORCH_MARK);
    private final Image goldSpot = SpriteArt.spot(SpriteArt.GOLD);
    private final Image daylightSpot = SpriteArt.spot(SpriteArt.DAYLIGHT);
    private final Image creaturePicture = SpriteArt.figure("creature");
    private final Image creatureGlow = SpriteArt.figure("creature-glow");
    private final Image bladePicture = SpriteArt.figure("blade");
    private final Image bladeGlow = SpriteArt.figure("blade-glow");
    private final Image creatureSpot = SpriteArt.spot(CREATURE_MARK);
    private final Image bladeSpot = SpriteArt.spot(BLADE_MARK);
    private final Trail trail = new Trail(SpriteArt.figure("yarn"));
    private final Group overviewMarks = new Group();
    private final List<Billboard> billboards = new ArrayList<>();
    private final Map<Integer, Billboard> creatureViews = new HashMap<>();
    private final Map<Integer, Creature> shownCreatures = new HashMap<>();
    private final Map<Position, Billboard> bladeViews = new HashMap<>();
    private final Label notice = new Label();
    private final PauseTransition noticeTimer = new PauseTransition(NOTICE_TIME);
    private final SoundPlayer sounds;
    private final Settings settings;
    private final Walker walker;
    private Game game;
    private MazeNode mazeNode;
    private Billboard hoard;
    private Timeline overview;
    private int nearestCreature;
    private boolean instant;

    /// Creates the view with a random maze, with sound and with the settings kept in the user's preferences, and
    /// shows the logo for a moment.
    public GameView() {
        this(ThreadLocalRandom.current().nextLong(1, MAX_SEED), SoundPlayer.open(), Settings.stored());
        showLogo();
        setCursor(crochetCursor());
    }

    /// Creates the view with the maze of a seed at normal difficulty, without sound and without keeping settings.
    ///
    /// @param seed the seed of the maze
    public GameView(final long seed) {
        this(seed, SoundPlayer.silent(), Settings.inMemory());
    }

    private GameView(final long seed, final SoundPlayer sounds, final Settings settings) {
        this.sounds = sounds;
        this.settings = settings;
        sounds.setMuted(settings.isMuted());
        sounds.setMusicOn(settings.isMusicOn());
        final var root = new Group(this.rig, this.ambient, this.world);
        // the torch comes first: JavaFX takes only a few point lights into account
        final var subScene = new SubScene(root, 0, 0, true, SceneAntialiasing.BALANCED);
        subScene.setFill(DARKNESS);
        subScene.setCamera(this.rig.camera());
        subScene.widthProperty().bind(widthProperty());
        subScene.heightProperty().bind(heightProperty());
        // a SubScene would otherwise keep the pane from getting smaller
        subScene.setManaged(false);

        StackPane.setAlignment(this.status, Pos.TOP_LEFT);
        StackPane.setMargin(this.status, new Insets(10, 14, 10, 14));
        this.messageText.setTextFill(Color.WHITE);
        this.messageText.setFont(Font.font(null, FontWeight.BOLD, 26));
        this.messageText.setTextAlignment(TextAlignment.CENTER);
        this.endPicture.setPreserveRatio(true);
        this.endPicture.setFitHeight(END_PICTURE_HEIGHT);
        this.message.setAlignment(Pos.CENTER);
        this.message.setPadding(new Insets(20, 32, 20, 32));
        this.message.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StatusBar.frame(this.message);
        final var buttons = createButtons();
        final var pad = createPad();
        widthProperty().subscribe(_ -> sizePad(pad));
        heightProperty().subscribe(_ -> sizePad(pad));
        this.notice.setTextFill(Color.WHITE);
        this.notice.setFont(Font.font(null, FontWeight.BOLD, 18));
        this.notice.setPadding(new Insets(10, 20, 10, 20));
        this.notice.setBackground(new Background(new BackgroundFill(MESSAGE_BACKGROUND, new CornerRadii(10),
                Insets.EMPTY)));
        this.notice.setVisible(false);
        StackPane.setAlignment(this.notice, Pos.TOP_CENTER);
        StackPane.setMargin(this.notice, new Insets(90, 14, 10, 14));
        this.noticeTimer.setOnFinished(_ -> this.notice.setVisible(false));
        getChildren().setAll(subScene, this.hands, pad, this.fight, this.status, buttons, this.notice,
                this.message, this.newMazePanel, this.help);
        setBackground(Background.fill(DARKNESS));
        setFocusTraversable(true);
        setOnKeyPressed(this::keyPressed);

        final var maze = createMaze(seed);
        final var start = Pose.start(maze);
        this.walker = new Walker(this::animate, this::stepped, maze, start);
        show(maze, start, seed);
        sceneProperty().subscribe(scene -> {
            if (scene == null) {
                this.rig.stopFlicker();
                this.sounds.stopLoop();
            } else {
                this.rig.startFlicker();
                this.sounds.startLoop(Sound.CRACKLE);
            }
        });
    }

    /// Replaces the maze by the maze of a seed and starts a new game at its entrance.
    ///
    /// @param seed the seed of the maze
    public void newMaze(final long seed) {
        final var maze = createMaze(seed);
        final var start = Pose.start(maze);
        this.rig.stopAnimation();
        this.walker.reset(maze, start);
        show(maze, start, seed);
    }

    /// Stops all sounds and releases the sound device; call when the view is no longer needed.
    public void close() {
        this.sounds.close();
    }

    /// Returns the smallest size of the view that shows the whole help. The view must be in a scene, because the
    /// size depends on the fonts and on the language.
    ///
    /// @return the size in pixels
    public Dimension2D smallestSize() {
        this.help.applyCss();
        return new Dimension2D(Math.ceil(this.help.prefWidth(-1)) + 2 * HELP_MARGIN,
                Math.ceil(this.help.prefHeight(-1)) + 2 * HELP_MARGIN);
    }

    /// Creates the maze of a seed, as large as the difficulty asks for.
    private Maze createMaze(final long seed) {
        final var rooms = this.settings.difficulty().rooms();
        return MazeGenerator.generate(rooms, rooms, seed);
    }

    private void show(final Maze maze, final Pose start, final long seed) {
        this.newMazePanel.setVisible(false);
        endOverview();
        this.fight.stop();
        this.trail.hide();
        this.billboards.forEach(Billboard::dispose);
        this.billboards.clear();
        hideNotice();
        this.creatureViews.clear();
        this.shownCreatures.clear();
        this.bladeViews.clear();
        this.game = new Game(maze, seed, this.settings.difficulty());
        this.rig.setOverviewHeight(this.settings.difficulty().overviewHeight());
        this.nearestCreature = this.game.nearestCreature();
        this.mazeNode = new MazeNode(maze, this.game.prisoners());

        final var entrance = new Billboard(this.entrancePicture, true, maze.entrance(), ENTRANCE_WIDTH,
                MazeGeometry.WALL_HEIGHT, this.rig.yaw());
        entrance.addLight(light(ENTRANCE_LIGHT, ENTRANCE_LIGHT_RANGE), MazeGeometry.WALL_HEIGHT * 0.8);
        this.hoard = new Billboard(this.hoardPicture, false, this.game.hoard(),
                width(this.hoardPicture, HOARD_HEIGHT), HOARD_HEIGHT, this.rig.yaw());
        this.hoard.addLight(light(HOARD_LIGHT, HOARD_LIGHT_RANGE), HOARD_HEIGHT * 0.6);
        this.billboards.add(entrance);
        this.billboards.add(this.hoard);
        for (final var prisoner : this.game.prisoners()) {
            addPrisoner(prisoner);
        }
        showCreatures();
        showBlades();

        // the sprites and marks come last, so that the maze behind them is drawn before their transparent parts
        this.world.getChildren().setAll(this.mazeNode, this.trail, this.overviewMarks);
        this.world.getChildren().addAll(this.billboards);
        this.rig.place(start);
        this.help.show(this.game.overviewCost());
        this.overviewCost.setText(Messages.format("game.overview.cost", this.game.overviewCost()));
        update();
    }

    /// Shows a fight, if the event is one: the creature leaps at the player, and a blade strikes.
    private void showFight(final Game.Event event) {
        if (event == Game.Event.FIGHT_WON_WITH_BLADE) {
            this.hands.strike();
        }
        if (event == Game.Event.FIGHT_WON_WITH_BLADE || event == Game.Event.FIGHT_WON) {
            this.fight.play(true);
        } else if (event == Game.Event.FIGHT_LOST) {
            this.fight.play(false);
        }
    }

    /// Brings the billboards of the creatures in line with the game: new ones appear, moved ones walk to their
    /// new block, and slain ones vanish.
    private void showCreatures() {
        final var alive = new HashSet<Integer>();
        for (final var creature : this.game.creatures()) {
            alive.add(creature.id());
            final var view = this.creatureViews.get(creature.id());
            if (view == null) {
                final var billboard = new Billboard(this.creaturePicture, false, creature.position(),
                        width(this.creaturePicture, CREATURE_HEIGHT), CREATURE_HEIGHT, this.rig.yaw());
                billboard.addOverlay(this.creatureGlow, true);
                this.creatureViews.put(creature.id(), billboard);
                addBillboard(billboard);
            } else if (!this.shownCreatures.get(creature.id()).position().equals(creature.position())) {
                walk(view, creature.position());
            }
            this.shownCreatures.put(creature.id(), creature);
        }
        for (final var id : List.copyOf(this.creatureViews.keySet())) {
            if (!alive.contains(id)) {
                removeBillboard(this.creatureViews.remove(id));
                this.shownCreatures.remove(id);
            }
        }
    }

    private void walk(final Billboard view, final Position target) {
        final var x = MazeGeometry.centerX(target);
        final var z = MazeGeometry.centerZ(target);
        if (this.instant) {
            view.setTranslateX(x);
            view.setTranslateZ(z);
        } else {
            new Timeline(new KeyFrame(CREATURE_STEP,
                    new KeyValue(view.translateXProperty(), x, Interpolator.EASE_BOTH),
                    new KeyValue(view.translateZProperty(), z, Interpolator.EASE_BOTH))).play();
        }
    }

    /// Brings the billboards of the blades in line with the game.
    private void showBlades() {
        final var blades = this.game.blades();
        for (final var block : blades) {
            if (!this.bladeViews.containsKey(block)) {
                final var billboard = new Billboard(this.bladePicture, false, block,
                        width(this.bladePicture, BLADE_HEIGHT),
                        BLADE_HEIGHT, this.rig.yaw());
                billboard.addOverlay(this.bladeGlow, true);
                this.bladeViews.put(block, billboard);
                addBillboard(billboard);
            }
        }
        for (final var block : List.copyOf(this.bladeViews.keySet())) {
            if (!blades.contains(block)) {
                removeBillboard(this.bladeViews.remove(block));
            }
        }
    }

    /// Adds a billboard to the world once the world is built; before, [#show] adds them all at once.
    private void addBillboard(final Billboard billboard) {
        this.billboards.add(billboard);
        if (this.world.getChildren().contains(this.mazeNode)) {
            this.world.getChildren().add(billboard);
        }
    }

    private void removeBillboard(final Billboard billboard) {
        billboard.dispose();
        this.billboards.remove(billboard);
        this.world.getChildren().remove(billboard);
    }

    private void showNotice(final String key) {
        this.notice.setText(Messages.format(key));
        this.notice.setVisible(true);
        this.noticeTimer.playFromStart();
    }

    private void hideNotice() {
        this.noticeTimer.stop();
        this.notice.setVisible(false);
    }

    /// Puts a prisoner into the niche, with eye sockets that glow green. They shine by themselves instead of
    /// being a light: JavaFX takes only a few point lights into account, and the torch must not lose out.
    private void addPrisoner(final Prisoner prisoner) {
        final var figure = new Billboard(this.prisonerPicture, false, width(this.prisonerPicture, PRISONER_HEIGHT),
                PRISONER_HEIGHT);
        figure.addOverlay(this.prisonerGlow, true);
        place(figure, prisoner, MazeGeometry.NICHE_DEPTH * 0.6, 0);
        this.billboards.add(figure);
    }

    /// Returns the width of a billboard that shows a picture undistorted at a height.
    private static double width(final Image picture, final double height) {
        return height * picture.getWidth() / picture.getHeight();
    }

    private static void place(final Billboard billboard, final Prisoner prisoner, final double depth,
            final double height) {
        final var spot = MazeGeometry.inNiche(prisoner, depth);
        billboard.setTranslateX(spot[0]);
        billboard.setTranslateY(-(MazeGeometry.NICHE_BOTTOM * MazeGeometry.WALL_HEIGHT + height));
        billboard.setTranslateZ(spot[1]);
        // it faces the player who looks at the niche
        billboard.turnTo(MazeGeometry.yaw(prisoner.niche()));
    }

    private static PointLight light(final Color color, final double range) {
        final var light = new PointLight(color);
        light.setLinearAttenuation(0.5);
        light.setQuadraticAttenuation(1.5);
        light.setMaxRange(range);
        return light;
    }

    private void stepped(final Position target) {
        final var events = this.game.step(target);
        this.sounds.play(Sound.STEP);
        for (final var event : events) {
            if (event == Game.Event.HOARD_TAKEN) {
                removeBillboard(this.hoard);
                this.hoard = null;
                // a trail to the hoard leads nowhere now
                this.trail.hide();
            }
            final var sound = switch (event) {
                case HOARD_TAKEN -> Sound.PICKUP;
                case BLADE_TAKEN -> Sound.BLADE;
                case FIGHT_WON_WITH_BLADE, FIGHT_WON, FIGHT_LOST -> Sound.FIGHT;
                case BLADE_DROPPED -> null;
            };
            final var text = switch (event) {
                case BLADE_TAKEN -> "notice.blade.taken";
                case BLADE_DROPPED -> "notice.blade.dropped";
                case FIGHT_WON_WITH_BLADE -> "notice.fight.blade";
                case FIGHT_WON -> "notice.fight.won";
                case HOARD_TAKEN, FIGHT_LOST -> null;
            };
            if (!this.instant) {
                showFight(event);
            }
            if (sound != null) {
                this.sounds.play(sound);
            }
            if (text != null) {
                showNotice(text);
            }
        }
        showCreatures();
        showBlades();
        if (this.game.isOver()) {
            this.sounds.play(this.game.state() == Game.State.WON ? Sound.WON : Sound.LOST);
            this.walker.disable();
            this.trail.hide();
            hideNotice();
        } else {
            this.game.prisonerAt(target).ifPresent(_ -> {
                this.trail.show(target, this.game.wayToGoal());
                this.sounds.play(Sound.PRISONER);
            });
            growlIfNear();
        }
        update();
    }

    /// Lets the nearest creature growl when it has come near, so that the player hears it before seeing it.
    private void growlIfNear() {
        final var nearest = this.game.nearestCreature();
        if (nearest != Distances.UNREACHABLE && nearest <= GROWL_DISTANCE
                && (this.nearestCreature == Distances.UNREACHABLE || nearest < this.nearestCreature)) {
            this.sounds.play(Sound.GROWL);
        }
        this.nearestCreature = nearest;
    }

    private void update() {
        this.rig.setTorchLevel(this.game.torchLevel());
        this.hands.setTorchLevel(this.game.torchLevel());
        final var goal = Messages.format(switch (this.game.state()) {
            case SEARCHING -> "game.goal.search";
            case RETURNING -> "game.goal.return";
            case WON -> "game.goal.won";
            case LOST -> "game.goal.lost";
            case DEFEATED -> "game.goal.defeated";
        });
        this.status.show(this.game.movesLeft(), this.game.torchLevel(), goal);
        final var playing = !this.game.isOver();
        this.hands.carry(playing && this.game.hasBlade(), playing && this.game.hasHoard());
        this.overviewButton.setOpacity(this.game.canOverview() ? 1 : UNAVAILABLE_OPACITY);
        this.bladeCost.setText(Messages.format("game.blade.cost", this.game.bladeCost()));
        this.bladeButton.setOpacity(this.game.canBuyBlade() ? 1 : UNAVAILABLE_OPACITY);
        final var over = switch (this.game.state()) {
            case WON -> Messages.format("game.won", this.game.movesLeft());
            case LOST -> Messages.format("game.lost");
            case DEFEATED -> Messages.format("game.defeated");
            case SEARCHING, RETURNING -> null;
        };
        this.message.setVisible(over != null);
        if (over != null) {
            this.messageText.setText(over);
            this.endPicture.setImage(this.game.state() == Game.State.WON ? this.wonPicture : this.lostPicture);
        }
    }

    /// Creates the buttons at the top right: the map and a blade, each with its cost beside it, and the help, and
    /// below them the switches for the sounds, the music and full screen and the key for a new maze, which asks for
    /// the difficulty first.
    private VBox createButtons() {
        priced(this.overviewButton, "map", this.overviewCost, this::startOverview);
        priced(this.bladeButton, "blade", this.bladeCost, this::buyBlade);
        // the blade points up
        this.bladeButton.getChildren().getFirst().setRotate(180);
        final var info = new ImageView(SpriteArt.figure("info"));
        info.setPreserveRatio(true);
        info.setFitHeight(BUTTON_HEIGHT);
        final var helpButton = new HBox(info);
        Buttons.make(helpButton, this::toggleHelp);
        final var top = new HBox(10, this.overviewButton, this.bladeButton, helpButton);
        top.setPickOnBounds(false);
        final var switches = new HBox(8, key(this.soundSwitch, SWITCH_HEIGHT, this::toggleSounds),
                key(this.musicSwitch, SWITCH_HEIGHT, this::toggleMusic),
                key(this.fullScreenSwitch, SWITCH_HEIGHT, this::toggleFullScreen),
                key(new ImageView(SpriteArt.figure("new-maze")), SWITCH_HEIGHT,
                        this::toggleNewMazePanel));
        switches.setPickOnBounds(false);
        switches.setAlignment(Pos.CENTER_RIGHT);
        updateSwitches();
        // one subscription that follows the window the view is in
        sceneProperty().flatMap(Scene::windowProperty)
                .flatMap(window -> window instanceof final Stage stage ? stage.fullScreenProperty() : null)
                .subscribe(_ -> updateSwitches());
        final var buttons = new VBox(10, top, switches);
        buttons.setAlignment(Pos.TOP_RIGHT);
        buttons.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        buttons.setPickOnBounds(false);
        StackPane.setAlignment(buttons, Pos.TOP_RIGHT);
        StackPane.setMargin(buttons, new Insets(10, 14, 10, 14));
        return buttons;
    }

    /// Creates the keys for moving at the bottom right, laid out like the arrow keys; [#sizePad] gives them their size.
    private VBox createPad() {
        final var forward = padKey("key-forward", Walker.Command.FORWARD);
        final var row = new HBox(PAD_GAP, padKey("key-left", Walker.Command.TURN_LEFT),
                padKey("key-back", Walker.Command.BACK), padKey("key-right", Walker.Command.TURN_RIGHT));
        row.setAlignment(Pos.CENTER);
        row.setPickOnBounds(false);
        final var pad = new VBox(PAD_GAP, forward, row);
        pad.setAlignment(Pos.BOTTOM_CENTER);
        pad.setPickOnBounds(false);
        pad.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(pad, Pos.BOTTOM_RIGHT);
        return pad;
    }

    private ImageView padKey(final String picture, final Walker.Command command) {
        final var view = key(new ImageView(SpriteArt.figure(picture)), PAD_MIN_HEIGHT, () -> move(command));
        this.padKeys.add(view);
        return view;
    }

    /// Fits the keys for moving to the size of the view, and keeps what the player holds clear of them.
    private void sizePad(final VBox pad) {
        final var height = Math.clamp(Math.min(getWidth() * PAD_WIDTH_SHARE, getHeight() * PAD_HEIGHT_SHARE),
                PAD_MIN_HEIGHT, PAD_MAX_HEIGHT);
        this.padKeys.forEach(view -> view.setFitHeight(height));
        StackPane.setMargin(pad, new Insets(0, PAD_RIGHT, height * PAD_BOTTOM_SHARE, 0));
        this.hands.setRightMargin(PAD_RIGHT + pad.prefWidth(-1) + PAD_GAP);
    }

    /// Makes a crocheted picture a key: a little larger under the mouse, and running an action when clicked.
    private static ImageView key(final ImageView view, final double height, final Runnable action) {
        view.setPreserveRatio(true);
        view.setFitHeight(height);
        view.setSmooth(true);
        view.setPickOnBounds(true);
        view.hoverProperty().subscribe(hover -> {
            view.setScaleX(hover ? Buttons.HOVER_SCALE : 1);
            view.setScaleY(hover ? Buttons.HOVER_SCALE : 1);
        });
        view.setOnMouseClicked(_ -> action.run());
        return view;
    }

    /// Returns the crocheted mouse pointer, in the size the system shows pointers best, with its tip as hot spot.
    private static Cursor crochetCursor() {
        final var picture = SpriteArt.figure("cursor");
        final var best = ImageCursor.getBestSize(picture.getWidth(), picture.getHeight());
        if (best.getHeight() <= 0) {
            return Cursor.DEFAULT;
        }
        final var scale = Math.min(best.getWidth() / picture.getWidth(),
                best.getHeight() / picture.getHeight());
        final var url = SpriteArt.class.getResource("/name/ulbricht/stitchmaze/sprites/cursor.png");
        final var image = new Image(url.toExternalForm(),
                picture.getWidth() * scale, picture.getHeight() * scale, true, true);
        return new ImageCursor(image, CURSOR_TIP_X * scale, CURSOR_TIP_Y * scale);
    }

    /// Makes a panel a button with a picture and its cost beside it.
    private static void priced(final HBox panel, final String picture, final Label cost, final Runnable action) {
        final var view = new ImageView(SpriteArt.figure(picture));
        view.setPreserveRatio(true);
        view.setFitHeight(BUTTON_HEIGHT);
        cost.setTextFill(Buttons.COLOR);
        cost.setFont(Font.font(null, FontWeight.BOLD, 18));
        cost.setMinWidth(Region.USE_PREF_SIZE);
        panel.getChildren().setAll(view, cost);
        panel.setAlignment(Pos.CENTER);
        Buttons.make(panel, action);
    }

    /// Buys a blade, if the player can pay for it and stands still and no panel hides the view.
    private void buyBlade() {
        if (this.overview != null || isPanelOpen() || this.walker.isMoving() || !this.game.canBuyBlade()) {
            return;
        }
        this.game.buyBlade();
        this.sounds.play(Sound.BLADE);
        showNotice("notice.blade.bought");
        update();
    }

    /// Lets the camera rise above the player, look down on the surroundings for a moment and come back, if the
    /// player can pay for it and stands still and no panel hides the view.
    private void startOverview() {
        if (this.overview != null || isPanelOpen() || this.walker.isMoving() || !this.game.canOverview()) {
            return;
        }
        this.game.overview();
        update();
        this.sounds.play(Sound.OVERVIEW);
        enterOverview();
        final var up = new KeyValue[] {
            new KeyValue(this.rig.liftProperty(), 1, Interpolator.EASE_BOTH),
            new KeyValue(this.ambient.colorProperty(), OVERVIEW_AMBIENT, Interpolator.EASE_BOTH),
        };
        final var down = new KeyValue[] {
            new KeyValue(this.rig.liftProperty(), 0, Interpolator.EASE_BOTH),
            new KeyValue(this.ambient.colorProperty(), AMBIENT, Interpolator.EASE_BOTH),
        };
        this.overview = new Timeline(
                new KeyFrame(OVERVIEW_RISE, up),
                new KeyFrame(OVERVIEW_RISE.add(OVERVIEW_HOLD), up),
                new KeyFrame(OVERVIEW_RISE.multiply(2).add(OVERVIEW_HOLD), down));
        this.overview.setOnFinished(_ -> endOverview());
        this.overview.play();
    }

    /// Shows the maze from above: the tops of the walls instead of the ceiling, and marks for the player, the
    /// blades, the creatures, the entrance and, until it is picked up, the hoard.
    private void enterOverview() {
        this.mazeNode.setFromAbove(true);
        // the hands stay down below with the player
        this.hands.setOverview(true);
        final var pose = this.walker.pose();
        final var marks = new ArrayList<Node>();
        marks.add(mark(this.daylightSpot, this.game.maze().entrance(), pose.facing()));
        if (!this.game.hasHoard()) {
            marks.add(mark(this.goldSpot, this.game.hoard(), pose.facing()));
        }
        for (final var blade : this.game.blades()) {
            marks.add(mark(this.bladeSpot, blade, pose.facing()));
        }
        for (final var creature : this.game.creatures()) {
            marks.add(mark(this.creatureSpot, creature.position(), pose.facing()));
        }
        marks.add(mark(this.torchArrow, pose.position(), pose.facing()));
        this.overviewMarks.getChildren().setAll(marks);
    }

    private static Node mark(final Image picture, final Position position, final Direction forward) {
        return MazeNode.meshView(List.of(MazeGeometry.floorMark(position, forward, MARK_SIZE, MARK_LIFT)),
                Billboard.material(picture, true));
    }

    private void endOverview() {
        if (this.overview != null) {
            this.overview.setOnFinished(null);
            this.overview.stop();
            this.overview = null;
        }
        this.rig.liftProperty().set(0);
        this.ambient.setColor(AMBIENT);
        if (this.mazeNode != null) {
            this.mazeNode.setFromAbove(false);
        }
        this.overviewMarks.getChildren().clear();
        this.hands.setOverview(false);
    }

    /// Returns the running game, for tests.
    ///
    /// @return the game
    Game game() {
        return this.game;
    }

    /// Returns where the player stands, for tests.
    ///
    /// @return the pose
    Pose pose() {
        return this.walker.pose();
    }

    /// Returns the button at the end of a game, for tests.
    ///
    /// @return the button
    HBox againButton() {
        return this.againButton;
    }

    /// Returns the choice of the difficulty of a new maze, for tests.
    ///
    /// @return the panel
    NewMazePanel newMazePanel() {
        return this.newMazePanel;
    }

    /// Shows or hides the choice of the difficulty of a new maze.
    void toggleNewMazePanel() {
        if (this.newMazePanel.isVisible()) {
            this.newMazePanel.setVisible(false);
        } else {
            this.help.setVisible(false);
            this.newMazePanel.show(this.settings.difficulty());
        }
    }

    /// Shows or hides the help, as `F1` does.
    void toggleHelp() {
        this.newMazePanel.setVisible(false);
        this.help.toggle();
    }

    /// Shows the overview at its highest point at once and leaves it there, for tests; costs no moves.
    void overviewInstantly() {
        enterOverview();
        this.rig.liftProperty().set(1);
        this.ambient.setColor(OVERVIEW_AMBIENT);
    }

    /// Shows the logo in the middle of the view for a moment, then lets it fade out.
    private void showLogo() {
        final var logo = new ImageView(SpriteArt.figure("logo"));
        logo.setPreserveRatio(true);
        logo.setFitWidth(LOGO_WIDTH);
        logo.setMouseTransparent(true);
        logo.setEffect(new DropShadow(30, Color.BLACK));
        getChildren().add(logo);
        final var fade = new Timeline(
                new KeyFrame(LOGO_HOLD, new KeyValue(logo.opacityProperty(), 1)),
                new KeyFrame(LOGO_HOLD.add(LOGO_FADE), new KeyValue(logo.opacityProperty(), 0)));
        fade.setOnFinished(_ -> getChildren().remove(logo));
        fade.play();
    }

    /// Carries out moves without animation, for tests: `W` forward, `S` back, `A` left, `D` right.
    ///
    /// @param move the key of the move
    void walkInstantly(final char move) {
        this.instant = true;
        try {
            final var command = command(KeyCode.getKeyCode(String.valueOf(move)));
            if (command != null) {
                this.walker.command(command);
            }
        } finally {
            this.instant = false;
        }
    }

    private void animate(final Pose from, final Pose to, final Runnable finished) {
        if (this.instant) {
            this.rig.place(to);
            finished.run();
        } else {
            if (!from.position().equals(to.position())) {
                this.hands.step();
            }
            this.rig.animate(from, to, finished);
        }
    }

    private void keyPressed(final KeyEvent event) {
        switch (event.getCode()) {
            case N -> newRandomMaze();
            case T -> toggleSounds();
            case M -> toggleMusic();
            case DIGIT1, NUMPAD1 -> changeDifficulty(Difficulty.EASY);
            case DIGIT2, NUMPAD2 -> changeDifficulty(Difficulty.NORMAL);
            case DIGIT3, NUMPAD3 -> changeDifficulty(Difficulty.HARD);
            case F11 -> toggleFullScreen();
            case SPACE -> startOverview();
            case F1 -> toggleHelp();
            case B -> buyBlade();
            default -> {
                final var command = command(event.getCode());
                if (command == null) {
                    return;
                }
                move(command);
            }
        }
        event.consume();
    }

    /// Chooses the difficulty, keeps it for later runs and starts a new maze with it.
    private void changeDifficulty(final Difficulty difficulty) {
        this.settings.setDifficulty(difficulty);
        newRandomMaze();
    }

    /// Starts a new game in a random maze.
    private void newRandomMaze() {
        newMaze(ThreadLocalRandom.current().nextLong(1, MAX_SEED));
    }

    /// Tells whether the help or the choice for a new maze hides the view; nothing may cost moves then.
    private boolean isPanelOpen() {
        return this.help.isVisible() || this.newMazePanel.isVisible();
    }

    /// Moves or turns the player, unless the camera is up in the air or a panel hides the view.
    private void move(final Walker.Command command) {
        if (this.overview == null && !isPanelOpen()) {
            this.walker.command(command);
        }
    }

    /// Lets the view fill the screen, or ends that.
    private void toggleFullScreen() {
        if (getScene() != null && getScene().getWindow() instanceof final Stage stage) {
            stage.setFullScreen(!stage.isFullScreen());
        }
    }

    /// Turns the sounds off or on and keeps the choice for later runs.
    private void toggleSounds() {
        this.sounds.setMuted(!this.sounds.isMuted());
        this.settings.setMuted(this.sounds.isMuted());
        updateSwitches();
    }

    /// Turns the music off or on and keeps the choice for later runs.
    private void toggleMusic() {
        this.sounds.setMusicOn(!this.sounds.isMusicOn());
        this.settings.setMusicOn(this.sounds.isMusicOn());
        updateSwitches();
    }

    /// Shows on the switches whether the sounds and the music are on and whether the view fills the screen.
    private void updateSwitches() {
        this.soundSwitch.setImage(SpriteArt.figure(this.sounds.isMuted() ? "sound-off" : "sound-on"));
        this.musicSwitch.setImage(SpriteArt.figure(this.sounds.isMusicOn() ? "music-on" : "music-off"));
        final var full = getScene() != null && getScene().getWindow() instanceof final Stage stage
                && stage.isFullScreen();
        this.fullScreenSwitch.setImage(SpriteArt.figure(full ? "full-screen-off" : "full-screen-on"));
    }

    private static Walker.Command command(final KeyCode code) {
        return switch (code) {
            case W, UP -> Walker.Command.FORWARD;
            case S, DOWN -> Walker.Command.BACK;
            case A, LEFT -> Walker.Command.TURN_LEFT;
            case D, RIGHT -> Walker.Command.TURN_RIGHT;
            case null, default -> null;
        };
    }
}
