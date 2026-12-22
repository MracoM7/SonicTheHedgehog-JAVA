package jsonic.controller;

import jsonic.model.world.Level;
import jsonic.utils.LevelConfig;

/** Interface of ControllerForModel: the only way to reach the Model. */
public interface IControllerForModel {

    public Level getLevel();

    public void setLevelConfig(LevelConfig levelConfig);

    // static methods
    public static IControllerForModel getInstance() {
        return ControllerForModel.getInstance();
    }
}
