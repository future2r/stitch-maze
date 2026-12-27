package name.ulbricht.stitchmaze.view;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Dimension2D;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import name.ulbricht.stitchmaze.Messages;
import name.ulbricht.stitchmaze.model.Difficulty;
import name.ulbricht.stitchmaze.model.Distances;
import name.ulbricht.stitchmaze.model.Game;
import name.ulbricht.stitchmaze.model.Maze;
import name.ulbricht.stitchmaze.model.MazeGenerator;
import name.ulbricht.stitchmaze.model.Pose;
import name.ulbricht.stitchmaze.model.Position;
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

    /// The space to keep around the help in the smallest view, in pixels.
    private static final double HELP_MARGIN = 10;

    /// How near a creature has to come, in steps, to be heard growling.
    private static final int GROWL_DISTANCE = 3;

    /// How wide the logo is shown at the start, in pixels, how long it stays and how long it takes to fade out.
    private static final double LOGO_WIDTH = 560;
    private static final Duration LOGO_HOLD = Duration.seconds(2.2);
    private static final Duration LOGO_FADE = Duration.seconds(0.8);

    private final ViewRig rig = new ViewRig();
    private final World world = new World(this.rig.yaw());
    private final Hands hands = new Hands(this.rig.flame());
    private final Overview overview = new Overview(this.rig, this.world, this.hands);
    private final FightScene fight = new FightScene();
    private final StatusBar status = new StatusBar();
    private final ButtonBar buttons = new ButtonBar(this::perform);
    private final MovePad movePad = new MovePad(this::move);
    private final Notice notice = new Notice();
    private final EndPanel endPanel = new EndPanel(this::toggleNewMazePanel);
    private final NewMazePanel newMazePanel = new NewMazePanel(this::changeDifficulty);
    private final HelpPanel help = new HelpPanel();
    private final SoundPlayer sounds;
    private final Settings settings;
    private final Walker walker;
    private Game game;
    /// The steps to the nearest creature after the last step.
    private int nearestCreature;
    /// Whether everything happens at once, without animations, for tests.
    private boolean instant;

    /// Creates the view with a random maze, with sound and with the settings kept in the user's preferences, and
    /// shows the logo for a moment.
    public GameView() {
        this(randomSeed(), SoundPlayer.open(), Settings.stored());
        showLogo();
        setCursor(SpriteArt.cursor());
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
        this.buttons.showMuted(sounds.isMuted());
        this.buttons.showMusicOn(sounds.isMusicOn());

        layOut();
        widthProperty().subscribe(_ -> fitMovePad());
        heightProperty().subscribe(_ -> fitMovePad());
        setFocusTraversable(true);
        setOnKeyPressed(this::keyPressed);

        final var maze = createMaze(seed);
        final var start = Pose.start(maze);
        this.walker = new Walker(this::animate, this::stepped, maze, start);
        startGame(maze, start, seed);
        sceneProperty().subscribe(this::sceneChanged);
    }

    /// Puts the panels over the view of the maze, each in its place.
    private void layOut() {
        StackPane.setAlignment(this.status, Pos.TOP_LEFT);
        StackPane.setMargin(this.status, new Insets(10, 14, 10, 14));
        StackPane.setAlignment(this.buttons, Pos.TOP_RIGHT);
        StackPane.setMargin(this.buttons, new Insets(10, 14, 10, 14));
        StackPane.setAlignment(this.movePad, Pos.BOTTOM_RIGHT);
        StackPane.setAlignment(this.notice, Pos.TOP_CENTER);
        StackPane.setMargin(this.notice, new Insets(90, 14, 10, 14));
        getChildren().setAll(createSubScene(), this.hands, this.movePad, this.fight, this.status, this.buttons,
                this.notice, this.endPanel, this.newMazePanel, this.help);
        setBackground(Background.fill(DARKNESS));
    }

    private SubScene createSubScene() {
        // the torch comes first: JavaFX takes only a few point lights into account
        final var root = new Group(this.rig, this.overview.ambient(), this.world);
        final var subScene = new SubScene(root, 0, 0, true, SceneAntialiasing.BALANCED);
        subScene.setFill(DARKNESS);
        subScene.setCamera(this.rig.camera());
        subScene.widthProperty().bind(widthProperty());
        subScene.heightProperty().bind(heightProperty());
        // a SubScene would otherwise keep the pane from getting smaller
        subScene.setManaged(false);
        return subScene;
    }

    /// Fits the keys for moving to the size of the view, and keeps what the player holds clear of them.
    private void fitMovePad() {
        this.movePad.fit(getWidth(), getHeight());
        this.hands.setRightMargin(this.movePad.occupiedWidth());
    }

    /// Lets the torch burn only while the view is in a scene.
    private void sceneChanged(final Scene scene) {
        if (scene == null) {
            this.rig.stopFlicker();
            this.sounds.stopLoop();
        } else {
            this.rig.startFlicker();
            this.sounds.startLoop(Sound.CRACKLE);
        }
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

    /// Replaces the maze by the maze of a seed and starts a new game at its entrance.
    ///
    /// @param seed the seed of the maze
    public void newMaze(final long seed) {
        final var maze = createMaze(seed);
        final var start = Pose.start(maze);
        this.rig.stopAnimation();
        this.walker.reset(maze, start);
        startGame(maze, start, seed);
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

    private static long randomSeed() {
        return ThreadLocalRandom.current().nextLong(1, MAX_SEED);
    }

    /// Creates the maze of a seed, as large as the difficulty asks for.
    private Maze createMaze(final long seed) {
        final var rooms = this.settings.difficulty().rooms();
        return MazeGenerator.generate(rooms, rooms, seed);
    }

    private void startGame(final Maze maze, final Pose start, final long seed) {
        final var difficulty = this.settings.difficulty();
        this.game = new Game(maze, seed, difficulty);
        this.nearestCreature = this.game.nearestCreature();

        this.newMazePanel.setVisible(false);
        this.fight.stop();
        this.notice.hide();
        this.world.show(this.game);
        this.overview.end();
        this.rig.setOverviewHeight(difficulty.overviewHeight());
        this.rig.place(start);
        this.help.setOverviewCost(this.game.overviewCost());
        update();
    }

    /// Plays a step the walker has taken, and shows and sounds what happens.
    private void stepped(final Position target) {
        final var events = this.game.step(target);
        this.sounds.play(Sound.STEP);
        events.forEach(this::showEvent);
        this.world.update(!this.instant);
        if (this.game.isOver()) {
            this.sounds.play(this.game.state() == Game.State.WON ? Sound.WON : Sound.LOST);
            this.walker.disable();
            this.world.hideTrail();
            this.notice.hide();
        } else {
            this.game.prisonerAt(target).ifPresent(_ -> {
                this.world.showTrail();
                this.sounds.play(Sound.PRISONER);
            });
            growlIfNear();
        }
        update();
    }

    private void showEvent(final Game.Event event) {
        switch (event) {
            case HOARD_TAKEN -> {
                this.world.removeHoard();
                // a trail to the hoard leads nowhere now
                this.world.hideTrail();
                this.sounds.play(Sound.PICKUP);
            }
            case BLADE_TAKEN -> {
                this.sounds.play(Sound.BLADE);
                this.notice.show("notice.blade.taken");
            }
            case BLADE_DROPPED -> this.notice.show("notice.blade.dropped");
            case FIGHT_WON_WITH_BLADE -> {
                showFight(event);
                this.notice.show("notice.fight.blade");
            }
            case FIGHT_WON -> {
                showFight(event);
                this.notice.show("notice.fight.won");
            }
            case FIGHT_LOST -> showFight(event);
            default -> throw new IllegalArgumentException("Unknown event " + event);
        }
    }

    /// Shows a fight: the creature leaps at the player, and a blade strikes.
    private void showFight(final Game.Event outcome) {
        this.sounds.play(Sound.FIGHT);
        if (this.instant) {
            return;
        }
        if (outcome == Game.Event.FIGHT_LOST) {
            this.fight.playLost();
        } else {
            this.fight.playWon();
        }
        if (outcome == Game.Event.FIGHT_WON_WITH_BLADE) {
            this.hands.strike();
        }
    }

    /// Lets the nearest creature growl when it has come near, so that the player hears it before seeing it.
    private void growlIfNear() {
        final var nearest = this.game.nearestCreature();
        final var isNear = nearest != Distances.UNREACHABLE && nearest <= GROWL_DISTANCE;
        final var hasComeNearer = this.nearestCreature == Distances.UNREACHABLE || nearest < this.nearestCreature;
        if (isNear && hasComeNearer) {
            this.sounds.play(Sound.GROWL);
        }
        this.nearestCreature = nearest;
    }

    /// Brings the torch, what the player holds and the panels in line with the game.
    private void update() {
        this.rig.setTorchLevel(this.game.torchLevel());
        this.hands.setTorchLevel(this.game.torchLevel());
        this.hands.carry(carried());
        this.status.show(this.game.movesLeft(), this.game.torchLevel(), goalText());
        this.buttons.showCosts(this.game);
        this.endPanel.update(this.game);
    }

    private Hands.Load carried() {
        if (this.game.isOver()) {
            return Hands.Load.NOTHING;
        }
        if (this.game.hasHoard()) {
            return Hands.Load.HOARD;
        }
        return this.game.hasBlade() ? Hands.Load.BLADE : Hands.Load.NOTHING;
    }

    private String goalText() {
        return Messages.format(switch (this.game.state()) {
            case SEARCHING -> "game.goal.search";
            case RETURNING -> "game.goal.return";
            case WON -> "game.goal.won";
            case LOST -> "game.goal.lost";
            case DEFEATED -> "game.goal.defeated";
        });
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
                final var command = moveCommand(event.getCode());
                if (command.isEmpty()) {
                    return;
                }
                move(command.get());
            }
        }
        event.consume();
    }

    private static Optional<Walker.Command> moveCommand(final KeyCode code) {
        return switch (code) {
            case W, UP -> Optional.of(Walker.Command.FORWARD);
            case S, DOWN -> Optional.of(Walker.Command.BACK);
            case A, LEFT -> Optional.of(Walker.Command.TURN_LEFT);
            case D, RIGHT -> Optional.of(Walker.Command.TURN_RIGHT);
            case null, default -> Optional.empty();
        };
    }

    private void perform(final ButtonBar.Action action) {
        final Runnable reaction = switch (action) {
            case OVERVIEW -> this::startOverview;
            case BUY_BLADE -> this::buyBlade;
            case HELP -> this::toggleHelp;
            case SOUNDS -> this::toggleSounds;
            case MUSIC -> this::toggleMusic;
            case FULL_SCREEN -> this::toggleFullScreen;
            case NEW_MAZE -> this::toggleNewMazePanel;
        };
        reaction.run();
    }

    /// Moves or turns the player, unless the camera is up in the air or a panel hides the view.
    private void move(final Walker.Command command) {
        if (!this.overview.isRunning() && !isPanelOpen()) {
            this.walker.command(command);
        }
    }

    /// Buys a blade, if the player can pay for it.
    private void buyBlade() {
        if (!isWaitingForPlayer() || !this.game.canBuyBlade()) {
            return;
        }
        this.game.buyBlade();
        this.sounds.play(Sound.BLADE);
        this.notice.show("notice.blade.bought");
        update();
    }

    /// Takes an overview, if the player can pay for it.
    private void startOverview() {
        if (!isWaitingForPlayer() || !this.game.canOverview()) {
            return;
        }
        this.game.overview();
        update();
        this.sounds.play(Sound.OVERVIEW);
        this.overview.start(this.walker.pose());
    }

    /// Tells whether the player stands still in the maze and no panel hides the view.
    private boolean isWaitingForPlayer() {
        return !this.overview.isRunning() && !isPanelOpen() && !this.walker.isMoving();
    }

    /// Tells whether the help or the choice for a new maze hides the view; nothing may cost moves then.
    private boolean isPanelOpen() {
        return this.help.isVisible() || this.newMazePanel.isVisible();
    }

    /// Chooses the difficulty, keeps it for later runs and starts a new maze with it.
    private void changeDifficulty(final Difficulty difficulty) {
        this.settings.setDifficulty(difficulty);
        newRandomMaze();
    }

    private void newRandomMaze() {
        newMaze(randomSeed());
    }

    /// Lets the view fill the screen, or ends that.
    private void toggleFullScreen() {
        if (getScene() != null && getScene().getWindow() instanceof final Stage stage) {
            stage.setFullScreen(!stage.isFullScreen());
        }
    }

    /// Turns the sounds off or on and keeps the choice for later runs.
    private void toggleSounds() {
        final var muted = !this.sounds.isMuted();
        this.sounds.setMuted(muted);
        this.settings.setMuted(muted);
        this.buttons.showMuted(muted);
    }

    /// Turns the music off or on and keeps the choice for later runs.
    private void toggleMusic() {
        final var musicOn = !this.sounds.isMusicOn();
        this.sounds.setMusicOn(musicOn);
        this.settings.setMusicOn(musicOn);
        this.buttons.showMusicOn(musicOn);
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
        this.overview.showInstantly(this.walker.pose());
    }

    /// Carries out moves without animation, for tests: `W` forward, `S` back, `A` left, `D` right.
    ///
    /// @param move the key of the move
    void walkInstantly(final char move) {
        this.instant = true;
        try {
            moveCommand(KeyCode.getKeyCode(String.valueOf(move))).ifPresent(this.walker::command);
        } finally {
            this.instant = false;
        }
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
        return this.endPanel.againButton();
    }

    /// Returns the choice of the difficulty of a new maze, for tests.
    ///
    /// @return the panel
    NewMazePanel newMazePanel() {
        return this.newMazePanel;
    }
}
