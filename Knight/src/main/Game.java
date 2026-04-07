package main;

import java.awt.Graphics;

import audio.AudioPlayer;
import gamestates.Credits;
import gamestates.GameOptions;
import gamestates.Gamestate;
import gamestates.Menu;
import gamestates.Playing;
import gamestates.Login;
import gamestates.Signup;
import ui.AudioOptions;
import database.Session;
import database.User;
import database.UserDAO;

public class Game implements Runnable {

    private GamePanel gamePanel;
    private Thread gameThread;
    private final int FPS_SET = 120;
    private final int UPS_SET = 200;

    private Playing playing;
    private Menu menu;
    private Credits credits;
    private GameOptions gameOptions;
    private AudioOptions audioOptions;
    private AudioPlayer audioPlayer;

    private Login login;
    private Signup signup;

    public final static int TILES_DEFAULT_SIZE = 32;
    public final static float SCALE = 1.0f;
    public final static int TILES_IN_WIDTH = 26;
    public final static int TILES_IN_HEIGHT = 14;
    public final static int TILES_SIZE = (int) (TILES_DEFAULT_SIZE * SCALE);
    public final static int GAME_WIDTH = TILES_SIZE * TILES_IN_WIDTH;
    public final static int GAME_HEIGHT = TILES_SIZE * TILES_IN_HEIGHT;

    private final boolean SHOW_FPS_UPS = true;

    public Game() {
        System.out.println("size: " + GAME_WIDTH + " : " + GAME_HEIGHT);

        initClasses();

        gamePanel = new GamePanel(this);
        new GameWindow(gamePanel);

        gamePanel.requestFocusInWindow();
        startGameLoop();

        // ✅ BACKUP SAVE WHEN GAME CLOSES
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutdown Save Triggered!");
            saveGameProgress();
        }));
    }

    private void initClasses() {
        audioOptions = new AudioOptions(this);
        audioPlayer = new AudioPlayer();
        menu = new Menu(this);
        playing = new Playing(this);
        credits = new Credits(this);
        gameOptions = new GameOptions(this);

        login = new Login(this);
        signup = new Signup(this);
    }

    private void startGameLoop() {
        gameThread = new Thread(this);
        gameThread.start();
    }

    public void update() {
        switch (Gamestate.state) {
            case MENU -> menu.update();
            case PLAYING -> {
                playing.update();

                if (System.currentTimeMillis() % 5000 < 20) {
                    saveGameProgress();
                }
            }
            case OPTIONS -> gameOptions.update();
            case CREDITS -> credits.update();
            case LOGIN -> login.update();
            case SIGNUP -> signup.update();

            case QUIT -> {
                System.out.println("QUIT SAVE TRIGGERED!");
                saveGameProgress();
                System.exit(0);
            }
        }
    }

    @SuppressWarnings("incomplete-switch")
    public void render(Graphics g) {
        switch (Gamestate.state) {
            case MENU -> menu.draw(g);
            case PLAYING -> playing.draw(g);
            case OPTIONS -> gameOptions.draw(g);
            case CREDITS -> credits.draw(g);
            case LOGIN -> login.draw(g);
            case SIGNUP -> signup.draw(g);
        }
    }

    @Override
    public void run() {

        double timePerFrame = 1000000000.0 / FPS_SET;
        double timePerUpdate = 1000000000.0 / UPS_SET;

        long previousTime = System.nanoTime();

        int frames = 0;
        int updates = 0;
        long lastCheck = System.currentTimeMillis();

        double deltaU = 0;
        double deltaF = 0;

        while (true) {

            long currentTime = System.nanoTime();

            deltaU += (currentTime - previousTime) / timePerUpdate;
            deltaF += (currentTime - previousTime) / timePerFrame;
            previousTime = currentTime;

            if (deltaU >= 1) {
                update();
                updates++;
                deltaU--;
            }

            if (deltaF >= 1) {
                gamePanel.repaint();
                frames++;
                deltaF--;
            }

            if (SHOW_FPS_UPS)
                if (System.currentTimeMillis() - lastCheck >= 1000) {
                    lastCheck = System.currentTimeMillis();
                    System.out.println("FPS: " + frames + " | UPS: " + updates);
                    frames = 0;
                    updates = 0;
                }
        }
    }

    public void saveGameProgress() {

        User user = Session.currentUser;

        if (user == null) {
            System.out.println("No user logged in. Skipping save.");
            return;
        }

        // ✅ GET LATEST DATA FROM GAME
        int health = playing.getPlayer().getCurrentHealth();
        int level = playing.getLevelManager().getLevelIndex();

        // ✅ IMPORTANT FIX: Level should be stored from 1 (not 0)
        level = level + 1;

        // ✅ UPDATE USER OBJECT FIRST
        user.setCurrentHealth(health);
        user.setLevel(level);

        System.out.println("Saving Game: Health=" + health + ", Level=" + level);

        // ✅ CALL DAO
        UserDAO.saveGameProgress(user);
    }

    public void windowFocusLost() {
        if (Gamestate.state == Gamestate.PLAYING)
            playing.getPlayer().resetDirBooleans();
    }

    public Menu getMenu() { return menu; }
    public Playing getPlaying() { return playing; }
    public Credits getCredits() { return credits; }
    public GameOptions getGameOptions() { return gameOptions; }
    public AudioOptions getAudioOptions() { return audioOptions; }
    public AudioPlayer getAudioPlayer() { return audioPlayer; }
    public Login getLogin() { return login; }
    public Signup getSignup() { return signup; }
}