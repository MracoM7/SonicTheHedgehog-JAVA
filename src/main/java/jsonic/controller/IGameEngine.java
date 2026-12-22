package jsonic.controller;

/** Interface of GameEngine. */
public interface IGameEngine {

    public void start();

    public int getCurrentFPS();

    // static methods
    public static IGameEngine getInstance() {
        return GameEngine.getInstance();
    }
}
