package gamestates;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import database.UserDAO;
import main.Game;
import utilz.LoadSave;

public class Signup {

    private Game game;

    private String username = "";
    private String password = "";

    private boolean typingUsername = true;

    private String message = "";

    private BufferedImage backgroundImgPink;

    public Signup(Game game) {
        this.game = game;
        backgroundImgPink = LoadSave.GetSpriteAtlas(LoadSave.MENU_BACKGROUND_IMG);
    }

    public void update() {}

    public void draw(Graphics g) {

        g.drawImage(backgroundImgPink, 0, 0, Game.GAME_WIDTH, Game.GAME_HEIGHT, null);

        g.setColor(Color.white);
        g.setFont(new Font("Arial", Font.BOLD, 30));
        g.drawString("SIGNUP", 200, 100);

        g.setFont(new Font("Dialog", Font.PLAIN, 20));

        g.drawString("Username: " + username, 150, 200);
        g.drawString("Password: " + "*".repeat(password.length()), 150, 250);

        g.drawString("Press ENTER to Register", 150, 320);
        g.drawString("Press TAB to switch field", 150, 350);
        g.drawString("ESC → Login", 150, 380);

        g.setColor(Color.green);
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
            attemptSignup();
        }

        else if (code == KeyEvent.VK_ESCAPE) {
            Gamestate.state = Gamestate.LOGIN;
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

    private void attemptSignup() {

        if (username.isEmpty() || password.isEmpty()) {
            message = "Fields cannot be empty!";
            return;
        }

        UserDAO dao = new UserDAO();
        boolean success = dao.register(username, password);

        if (success) {
            message = "Registered Successfully!";
            username = "";
            password = "";
            Gamestate.state = Gamestate.LOGIN;
        } else {
            message = "Username already exists!";
        }
    }

}