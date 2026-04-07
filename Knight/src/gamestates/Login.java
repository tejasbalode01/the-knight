package gamestates;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;

import database.Session;
import database.User;
import database.UserDAO;
import main.Game;
import utilz.LoadSave;

public class Login {

    private Game game;

    private String username = "";
    private String password = "";

    private boolean typingUsername = true;
    private String message = "";

    private BufferedImage backgroundImgPink;

    public Login(Game game) {
        this.game = game;
        backgroundImgPink = LoadSave.GetSpriteAtlas(LoadSave.MENU_BACKGROUND_IMG);
    }

    public void update() {}

    public void draw(Graphics g) {

        g.drawImage(backgroundImgPink, 0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT, null);

        g.setColor(Color.white);
        g.setFont(new Font("Arial", Font.BOLD, 30));
        g.drawString("LOGIN", 200, 100);

        g.setFont(new Font("Dialog", Font.PLAIN, 20));

        g.drawString("Username: " + username, 150, 200);
        g.drawString("Password: " + "*".repeat(password.length()), 150, 250);

        g.drawString("Press ENTER to Login", 150, 320);
        g.drawString("Press TAB to switch", 150, 350);
        g.drawString("ESC → Signup", 150, 380);

        g.setColor(Color.red);
        g.drawString(message, 150, 420);
    }

    public void keyPressed(KeyEvent e) {

        int code = e.getKeyCode();

        if (code == KeyEvent.VK_TAB) {
            typingUsername = !typingUsername;
        }

        else if (code == KeyEvent.VK_BACK_SPACE) {
            if (typingUsername && username.length() > 0)
                username = username.substring(0, username.length() - 1);
            else if (!typingUsername && password.length() > 0)
                password = password.substring(0, password.length() - 1);
        }

        else if (code == KeyEvent.VK_ENTER) {
            attemptLogin();
        }

        else if (code == KeyEvent.VK_ESCAPE) {
            Gamestate.state = Gamestate.SIGNUP;
        }

        else {
            if (e.isActionKey()) return;

            char c = e.getKeyChar();

            if (c >= 32 && c <= 126) {
                if (typingUsername)
                    username += c;
                else
                    password += c;
            }
        }
    }

    private void attemptLogin() {

        if (username.isEmpty() || password.isEmpty()) {
            message = "Please fill all fields!";
            return;
        }

        UserDAO dao = new UserDAO();
        User user = dao.login(username, password);

        if (user != null) {

            Session.currentUser = user;

            var playing = game.getPlaying();

            // ✅ FIX: Convert DB level (1-based) → Game level (0-based)
            int levelIndex = Math.max(0, user.getLevel() - 1);

            playing.getLevelManager().setLevelIndex(levelIndex);
            playing.getLevelManager().loadNextLevel();

            // ✅ Set spawn correctly
            playing.getPlayer().setSpawn(
                    playing.getLevelManager().getCurrentLevel().getPlayerSpawn()
            );

            // ✅ Restore health
            playing.getPlayer().setHealth(user.getCurrentHealth());

            // ✅ Rank (only display, not stored)
            int rank = UserDAO.getUserRank(user.getId());
            System.out.println("Your Rank: " + rank);

            // ✅ Date (unchanged)
            if (user.getLastLogin() != null) {
                DateTimeFormatter formatter =
                        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

                System.out.println("Last Login: " +
                        user.getLastLogin().format(formatter));
            } else {
                System.out.println("First time login!");
            }

            username = "";
            password = "";
            message = "";

            Gamestate.state = Gamestate.PLAYING;

        } else {
            message = "Invalid Username or Password!";
        }
    }
}