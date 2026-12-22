package jsonic.controller;

import jsonic.model.world.Level;
import jsonic.utils.LevelConfig;
import jsonic.utils.LevelRegistry;
import jsonic.view.audio.AudioPlayerAdapter;

/** Singleton that owns the current Level and builds a new one when another level is chosen. */
public class ControllerForModel implements IControllerForModel {

    private static ControllerForModel instance = null;

    private Level level;
    private LevelConfig selectedLevelConfig = LevelRegistry.LEVEL_01;

    // Level sees it only as IAudioPlayer, so the Model doesn't import the View
    private final AudioPlayerAdapter audio = new AudioPlayerAdapter();

    private ControllerForModel() {}

    // private methods
    private Level buildLevel() {
        return new Level(selectedLevelConfig, audio);
    }

    // instance methods
    @Override
    public Level getLevel() {
        if (level == null) level = buildLevel();
        return level;
    }

    @Override
    public void setLevelConfig(LevelConfig levelConfig) {
        this.selectedLevelConfig = levelConfig;
        this.level = null; // built again by getLevel()
    }

    // static methods
    public static ControllerForModel getInstance() {
        if (instance == null) {
            instance = new ControllerForModel();
        }
        return instance;
    }
}
