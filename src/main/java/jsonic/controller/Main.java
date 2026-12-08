package jsonic.controller;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        // Swing components must be created on the Event Dispatch Thread: start() builds the
        // window there, then hands the game itself over to GameLoop's own thread
        SwingUtilities.invokeLater(() -> IGameEngine.getInstance().start());
    }
}