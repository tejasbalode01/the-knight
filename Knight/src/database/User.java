package database;

import java.time.LocalDateTime;

public class User {

    private int id;
    private String username;
    private int currentHealth;
    private int rank;
    private int level;
    private LocalDateTime lastLogin;
    private int playCount;

    public User(int id, String username, int health, int rank, int level) {
        this.id = id;
        this.username = username;
        this.currentHealth = health;
        this.rank = rank;
        this.level = level;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }

    public int getCurrentHealth() { return currentHealth; }
    public void setCurrentHealth(int currentHealth) { this.currentHealth = currentHealth; }

    public int getRank() { return rank; }
    public void setRank(int rank) { this.rank = rank; }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }

    public int getPlayCount() { return playCount; }
    public void setPlayCount(int playCount) { this.playCount = playCount; }
}