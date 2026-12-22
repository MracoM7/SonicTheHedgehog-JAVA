package jsonic.controller;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        // Swing components must be created on the event thread
        SwingUtilities.invokeLater(() -> IGameEngine.getInstance().start());
    }
}