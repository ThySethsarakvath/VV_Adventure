package main;

import javax.swing.*;

public class Main {

    public static JFrame window;

    // VV Adventure main program
    public static void main(String[] args) {

        // macOS-specific properties for smooth rendering
        System.setProperty("apple.laf.useScreenMenuBar", "true");
        System.setProperty("apple.awt.application.name", "VV_Adventure");
        System.setProperty("sun.java2d.opengl", "true");

        window = new JFrame();
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(false);
        window.setTitle("VV_Adventure");
        new Main().setIcon();

        GamePanel gamePanel = new GamePanel();
        window.add(gamePanel);

        gamePanel.config.loadConfig();
        if (gamePanel.fullScreenOn) {
            window.setUndecorated(true);
        }

        window.pack();

        window.setLocationRelativeTo(null);
        window.setVisible(true);

        gamePanel.setupGame();
        gamePanel.startGameThread();
    }

    public void setIcon() {
        try {
            ImageIcon icon = new ImageIcon(getClass().getClassLoader().getResource("player/Steve_down_stand.png"));
            window.setIconImage(icon.getImage());
        } catch (Exception e) {
            // Icon not critical, skip on failure
        }
    }
}