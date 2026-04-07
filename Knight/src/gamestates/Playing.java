package gamestates;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import audio.AudioPlayer;

import java.util.ArrayList;

import entities.EnemyManager;
import entities.Player;
import levels.LevelManager;
import main.Game;
import objects.ObjectManager;
import ui.GameCompletedOverlay;
import ui.GameOverOverlay;
import ui.LevelCompletedOverlay;
import ui.PauseOverlay;
import utilz.LoadSave;
import effects.DialogueEffect;
import effects.Rain;

import static utilz.Constants.Environment.*;
import static utilz.Constants.Dialogue.*;

import java.awt.geom.Point2D; 



public class Playing extends State implements Statemethods {

	private Player player;
	private LevelManager levelManager;
	private EnemyManager enemyManager;
	private ObjectManager objectManager;
	private PauseOverlay pauseOverlay;
	private GameOverOverlay gameOverOverlay;
	private GameCompletedOverlay gameCompletedOverlay;
	private LevelCompletedOverlay levelCompletedOverlay;
	private Rain rain;

	private boolean paused = false;

	private int xLvlOffset;
	private int leftBorder = (int) (0.25 * Game.GAME_WIDTH);
	private int rightBorder = (int) (0.75 * Game.GAME_WIDTH);
	private int maxLvlOffsetX;

	private BufferedImage[] backgroundImgs;
	private BufferedImage bigCloud, smallCloud, shipImgs[];
	private BufferedImage[] questionImgs, exclamationImgs;
	private ArrayList<DialogueEffect> dialogEffects = new ArrayList<>();

	private int[] smallCloudsPos;
	private Random rnd = new Random();

	private boolean gameOver;
	private boolean lvlCompleted;
	private boolean gameCompleted;
	private boolean playerDying;
	private boolean drawRain;
	private boolean timeStopped;
	private int timeStopTick = 0;
	private int timeStopMaxDuration = 200 * 15; // 200 UPS * 10 seconds = 2000 ticks
	
	// NEW TIME REVERSE & LIVES VARIABLES:
    private int lives = 3; 
    private ArrayList<Point2D.Float> posHistory = new ArrayList<>();
    private final int MAX_HISTORY_TICKS = 200 * 5; // 200 UPS * 5 seconds = 1000 ticks

	// Ship will be decided to drawn here. It's just a cool addition to the game
	// for the first level. Hinting on that the player arrived with the boat.

	// If you would like to have it on more levels, add a value for objects when
	// creating the level from lvlImgs. Just like any other object.

	// Then play around with position values so it looks correct depending on where
	// you want
	// it.

	private boolean drawShip = true;
	private int shipAni, shipTick, shipDir = 1;
	private float shipHeightDelta, shipHeightChange = 0.05f * Game.SCALE;

	public Playing(Game game) {
		super(game);
	    initClasses();
	    
	    // REMOVE THIS:
	    // backgroundImg = LoadSave.GetSpriteAtlas(LoadSave.PLAYING_BG_IMG);
	    
	    // ADD THIS: Set the array size to however many backgrounds you have
	 // Initialize array to hold exactly 2 backgrounds
	    backgroundImgs = new BufferedImage[3]; 
	    
	    // Assign Level 1 background to index 0
	    backgroundImgs[0] = LoadSave.GetSpriteAtlas(LoadSave.BG_LEVEL_1); 
	    
	    // Assign Level 2 background to index 1
	    backgroundImgs[1] = LoadSave.GetSpriteAtlas(LoadSave.BG_LEVEL_2);
	    
	    backgroundImgs[2] = LoadSave.GetSpriteAtlas(LoadSave.BG_LEVEL_3);
	    
		bigCloud = LoadSave.GetSpriteAtlas(LoadSave.BIG_CLOUDS);
		smallCloud = LoadSave.GetSpriteAtlas(LoadSave.SMALL_CLOUDS);
		smallCloudsPos = new int[8];
		for (int i = 0; i < smallCloudsPos.length; i++)
			smallCloudsPos[i] = (int) (90 * Game.SCALE) + rnd.nextInt((int) (100 * Game.SCALE));

		shipImgs = new BufferedImage[4];
		BufferedImage temp = LoadSave.GetSpriteAtlas(LoadSave.SHIP);
		for (int i = 0; i < shipImgs.length; i++)
			shipImgs[i] = temp.getSubimage(i * 78, 0, 78, 72);

		loadDialogue();
		calcLvlOffset();
		loadStartLevel();
		setDrawRainBoolean();
	}

	private void loadDialogue() {
		loadDialogueImgs();

		// Load dialogue array with premade objects, that gets activated when needed.
		// This is a simple
		// way of avoiding ConcurrentModificationException error. (Adding to a list that
		// is being looped through.

		for (int i = 0; i < 10; i++)
			dialogEffects.add(new DialogueEffect(0, 0, EXCLAMATION));
		for (int i = 0; i < 10; i++)
			dialogEffects.add(new DialogueEffect(0, 0, QUESTION));

		for (DialogueEffect de : dialogEffects)
			de.deactive();
	}

	private void loadDialogueImgs() {
		BufferedImage qtemp = LoadSave.GetSpriteAtlas(LoadSave.QUESTION_ATLAS);
		questionImgs = new BufferedImage[5];
		for (int i = 0; i < questionImgs.length; i++)
			questionImgs[i] = qtemp.getSubimage(i * 14, 0, 14, 12);

		BufferedImage etemp = LoadSave.GetSpriteAtlas(LoadSave.EXCLAMATION_ATLAS);
		exclamationImgs = new BufferedImage[5];
		for (int i = 0; i < exclamationImgs.length; i++)
			exclamationImgs[i] = etemp.getSubimage(i * 14, 0, 14, 12);
	}

	public void loadNextLevel() {
		levelManager.setLevelIndex(levelManager.getLevelIndex() + 1);
		levelManager.loadNextLevel();
		player.setSpawn(levelManager.getCurrentLevel().getPlayerSpawn());
		resetAll();
		drawShip = false;
	}

	private void loadStartLevel() {
		enemyManager.loadEnemies(levelManager.getCurrentLevel());
		objectManager.loadObjects(levelManager.getCurrentLevel());
	}

	private void calcLvlOffset() {
		maxLvlOffsetX = levelManager.getCurrentLevel().getLvlOffset();
	}

	private void initClasses() {
		levelManager = new LevelManager(game);
		enemyManager = new EnemyManager(this);
		objectManager = new ObjectManager(this);

		player = new Player(200, 200, (int) (64 * Game.SCALE), (int) (40 * Game.SCALE), this);
		player.loadLvlData(levelManager.getCurrentLevel().getLevelData());
		player.setSpawn(levelManager.getCurrentLevel().getPlayerSpawn());

		pauseOverlay = new PauseOverlay(this);
		gameOverOverlay = new GameOverOverlay(this);
		levelCompletedOverlay = new LevelCompletedOverlay(this);
		gameCompletedOverlay = new GameCompletedOverlay(this);

		rain = new Rain();
	}

	@Override
	public void update() {
	    if (paused)
	        pauseOverlay.update();
	    else if (lvlCompleted)
	        levelCompletedOverlay.update();
	    else if (gameCompleted)
	        gameCompletedOverlay.update();
	    else if (gameOver)
	        gameOverOverlay.update();
	    else if (playerDying)
	        player.update();
	    else {
	        // ALWAYS update the player and the camera bounds so you can move
	        player.update();
	        checkCloseToBorder();
	        
	        if (timeStopped) {
	            // Count the ticks while time is stopped
	            timeStopTick++;
	            if (timeStopTick >= timeStopMaxDuration) {
	                // 10 seconds have passed! Resume time and reset the counter.
	                timeStopped = false;
	                timeStopTick = 0;
	            }
	        } else {
	            // ONLY update the rest of the world if time is NOT stopped
	            updateDialogue();
	            if (drawRain)
	                rain.update(xLvlOffset);
	            levelManager.update();
	            objectManager.update(levelManager.getCurrentLevel().getLevelData(), player);
	            enemyManager.update(levelManager.getCurrentLevel().getLevelData());
	            if (drawShip)
	                updateShipAni();
	        }
	    }
	}
	
	private void updateShipAni() {
		shipTick++;
		if (shipTick >= 35) {
			shipTick = 0;
			shipAni++;
			if (shipAni >= 4)
				shipAni = 0;
		}

		shipHeightDelta += shipHeightChange * shipDir;
		shipHeightDelta = Math.max(Math.min(10 * Game.SCALE, shipHeightDelta), 0);

		if (shipHeightDelta == 0)
			shipDir = 1;
		else if (shipHeightDelta == 10 * Game.SCALE)
			shipDir = -1;

	}

	private void updateDialogue() {
		for (DialogueEffect de : dialogEffects)
			if (de.isActive())
				de.update();
	}

	private void drawDialogue(Graphics g, int xLvlOffset) {
		for (DialogueEffect de : dialogEffects)
			if (de.isActive()) {
				if (de.getType() == QUESTION)
					g.drawImage(questionImgs[de.getAniIndex()], de.getX() - xLvlOffset, de.getY(), DIALOGUE_WIDTH, DIALOGUE_HEIGHT, null);
				else
					g.drawImage(exclamationImgs[de.getAniIndex()], de.getX() - xLvlOffset, de.getY(), DIALOGUE_WIDTH, DIALOGUE_HEIGHT, null);
			}
	}

	public void addDialogue(int x, int y, int type) {
		// Not adding a new one, we are recycling. #ThinkGreen lol
		dialogEffects.add(new DialogueEffect(x, y - (int) (Game.SCALE * 15), type));
		for (DialogueEffect de : dialogEffects)
			if (!de.isActive())
				if (de.getType() == type) {
					de.reset(x, -(int) (Game.SCALE * 15));
					return;
				}
	}

	private void checkCloseToBorder() {
		int playerX = (int) player.getHitbox().x;
		int diff = playerX - xLvlOffset;

		if (diff > rightBorder)
			xLvlOffset += diff - rightBorder;
		else if (diff < leftBorder)
			xLvlOffset += diff - leftBorder;

		xLvlOffset = Math.max(Math.min(xLvlOffset, maxLvlOffsetX), 0);
	}

	@Override
	public void draw(Graphics g) {
	    // Get the current level index (0 for Level 1, 1 for Level 2, etc.)
	    int levelIndex = levelManager.getLevelIndex();
	    
	    // Use modulo (%) to prevent the game from crashing if you have more levels than backgrounds.
	    // If you are on level 3 but only have 2 backgrounds, it will loop back to background 1.
	    int bgIndex = levelIndex % backgroundImgs.length;
	    
	    // Draw the corresponding background
	    g.drawImage(backgroundImgs[bgIndex], 0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT, null);
	    
	    drawClouds(g);
	    if (drawRain)
	        rain.draw(g, xLvlOffset);
	    if (drawShip)
	        g.drawImage(shipImgs[shipAni], (int) (100 * Game.SCALE) - xLvlOffset, (int) ((288 * Game.SCALE) + shipHeightDelta), (int) (78 * Game.SCALE), (int) (72 * Game.SCALE), null);
	    
	    levelManager.draw(g, xLvlOffset);
	    objectManager.draw(g, xLvlOffset);
	    enemyManager.draw(g, xLvlOffset);
	    player.render(g, xLvlOffset);
	    objectManager.drawBackgroundTrees(g, xLvlOffset);
	    drawDialogue(g, xLvlOffset);

	    // ==========================================
	    // ADD THIS NEW BLOCK: Time Stop Visuals
	    // ==========================================
	    if (timeStopped) {
	        // 1. Draw a semi-transparent blue "Time Freeze" filter over the game
	        g.setColor(new Color(0, 150, 255, 60)); // R, G, B, Alpha(Transparency)
	        g.fillRect(0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT);

	        // 2. Calculate the remaining time
	        int remainingTicks = timeStopMaxDuration - timeStopTick;
	        float remainingSeconds = remainingTicks / 200.0f; // 200 Updates = 1 Second

	        // 3. Draw the Timer Text on the screen
	        g.setColor(Color.WHITE);
	        // You can adjust the X and Y coordinates to place the timer wherever you like
	        String timerText = String.format("TIME FROZEN: %.1f", remainingSeconds);
	        g.drawString(timerText, (int)(Game.GAME_WIDTH / 2.2f), (int)(40 * Game.SCALE));
	    }
	    // ==========================================

	    if (paused) {
	        g.setColor(new Color(0, 0, 0, 150));
	        g.fillRect(0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT);
	        pauseOverlay.draw(g);
	    } else if (gameOver)
	        gameOverOverlay.draw(g);
	    else if (lvlCompleted)
	        levelCompletedOverlay.draw(g);
	    else if (gameCompleted)
	        gameCompletedOverlay.draw(g);
	}

	private void drawClouds(Graphics g) {
		for (int i = 0; i < 4; i++)
			g.drawImage(bigCloud, i * BIG_CLOUD_WIDTH - (int) (xLvlOffset), (int) (204 * Game.SCALE), BIG_CLOUD_WIDTH, BIG_CLOUD_HEIGHT*3, null);

		for (int i = 0; i < smallCloudsPos.length; i++)
			g.drawImage(smallCloud, SMALL_CLOUD_WIDTH * 4 * i - (int) (xLvlOffset * 0.7), smallCloudsPos[i], SMALL_CLOUD_WIDTH, SMALL_CLOUD_HEIGHT, null);
	}

	public void setGameCompleted() {
		gameCompleted = true;
	}

	public void resetGameCompleted() {
		gameCompleted = false;
	}

	public void resetAll() {
	    gameOver = false;
	    paused = false;
	    lvlCompleted = false;
	    playerDying = false;
	    drawRain = false;
	    
	    // ADD THESE TWO LINES: Ensure time is flowing on restart
	    timeStopped = false;
	    timeStopTick = 0;

	    setDrawRainBoolean();
	    player.resetAll();
	    enemyManager.resetAllEnemies();
	    objectManager.resetAllObjects();
	    dialogEffects.clear();
	}

	private void setDrawRainBoolean() {
		// This method makes it rain 20% of the time you load a level.
		if (rnd.nextFloat() >= 0.8f)
			drawRain = true;
	}

	public void setGameOver(boolean gameOver) {
		this.gameOver = gameOver;
	}

	public void checkObjectHit(Rectangle2D.Float attackBox) {
		objectManager.checkObjectHit(attackBox);
	}

	public void checkEnemyHit(Rectangle2D.Float attackBox) {
		enemyManager.checkEnemyHit(attackBox);
	}

	public void checkPotionTouched(Rectangle2D.Float hitbox) {
		objectManager.checkObjectTouched(hitbox);
	}

	public void checkSpikesTouched(Player p) {
		objectManager.checkSpikesTouched(p);
	}

	@Override
	public void mouseClicked(MouseEvent e) {
		if (!gameOver) {
			if (e.getButton() == MouseEvent.BUTTON1)
				player.setAttacking(true);
			else if (e.getButton() == MouseEvent.BUTTON3)
				player.powerAttack();
		}
	}

	@Override
	public void keyPressed(KeyEvent e) {
		if (!gameOver && !gameCompleted && !lvlCompleted)
			switch (e.getKeyCode()) {
			case KeyEvent.VK_A:
				player.setLeft(true);
				break;
			case KeyEvent.VK_D:

				player.setRight(true);
				break;
			case KeyEvent.VK_SPACE:
				player.setJump(true);
				break;
			case KeyEvent.VK_ESCAPE:
			    paused = !paused;
			    if (paused) {
			        // Play the time stop music when the pause screen opens
			        game.getAudioPlayer().playSong(AudioPlayer.TIME_STOP);
			    } else {
			        // Revert back to the level music when unpausing via the ESC key
			        game.getAudioPlayer().setLevelSong(levelManager.getLevelIndex());
			    }
			    break;
			case KeyEvent.VK_T:
	            timeStopped = !timeStopped;
	         // Reset the timer if the player manually resumes time
	            if (timeStopped) {
	                // Play the time stop music
	                game.getAudioPlayer().playSong(AudioPlayer.TIME_STOP);
	            } else {
	                // Reset the timer and resume normal level music
	                timeStopTick = 0;
	                game.getAudioPlayer().setLevelSong(levelManager.getLevelIndex());
	            }
			}
	}

	@Override
	public void keyReleased(KeyEvent e) {
		if (!gameOver && !gameCompleted && !lvlCompleted)
			switch (e.getKeyCode()) {
			case KeyEvent.VK_A:
				player.setLeft(false);
				break;
			case KeyEvent.VK_D:
				player.setRight(false);
				break;
			case KeyEvent.VK_SPACE:
				player.setJump(false);
				break;
			}
	}

	public void mouseDragged(MouseEvent e) {
		if (!gameOver && !gameCompleted && !lvlCompleted)
			if (paused)
				pauseOverlay.mouseDragged(e);
	}

	@Override
	public void mousePressed(MouseEvent e) {
		if (gameOver)
			gameOverOverlay.mousePressed(e);
		else if (paused)
			pauseOverlay.mousePressed(e);
		else if (lvlCompleted)
			levelCompletedOverlay.mousePressed(e);
		else if (gameCompleted)
			gameCompletedOverlay.mousePressed(e);

	}

	@Override
	public void mouseReleased(MouseEvent e) {
		if (gameOver)
			gameOverOverlay.mouseReleased(e);
		else if (paused)
			pauseOverlay.mouseReleased(e);
		else if (lvlCompleted)
			levelCompletedOverlay.mouseReleased(e);
		else if (gameCompleted)
			gameCompletedOverlay.mouseReleased(e);
	}

	@Override
	public void mouseMoved(MouseEvent e) {
		if (gameOver)
			gameOverOverlay.mouseMoved(e);
		else if (paused)
			pauseOverlay.mouseMoved(e);
		else if (lvlCompleted)
			levelCompletedOverlay.mouseMoved(e);
		else if (gameCompleted)
			gameCompletedOverlay.mouseMoved(e);
	}

	public void setLevelCompleted(boolean levelCompleted) {
		game.getAudioPlayer().lvlCompleted();
		if (levelManager.getLevelIndex() + 1 >= levelManager.getAmountOfLevels()) {
			// No more levels
			gameCompleted = true;
			levelManager.setLevelIndex(0);
			levelManager.loadNextLevel();
			resetAll();
			return;
		}
		this.lvlCompleted = levelCompleted;
	}

	public void setMaxLvlOffset(int lvlOffset) {
		this.maxLvlOffsetX = lvlOffset;
	}

	public void unpauseGame() {
		paused = false;
	}

	public void windowFocusLost() {
		player.resetDirBooleans();
	}

	public Player getPlayer() {
		return player;
	}

	public EnemyManager getEnemyManager() {
		return enemyManager;
	}

	public ObjectManager getObjectManager() {
		return objectManager;
	}

	public LevelManager getLevelManager() {
		return levelManager;
	}

	public void setPlayerDying(boolean playerDying) {
		this.playerDying = playerDying;
		// ADD THESE LINES: Instantly unfreeze time if the player dies
	    if (playerDying) {
	        timeStopped = false;
	        timeStopTick = 0;
	    }
	}
}