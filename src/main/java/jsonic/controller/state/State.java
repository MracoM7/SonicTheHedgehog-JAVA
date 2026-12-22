package jsonic.controller.state;

import jsonic.controller.IControllerForModel;
import jsonic.controller.IControllerForView;
import jsonic.model.input.InputSnapshot;
import jsonic.model.world.Level;
import jsonic.view.IRenderSnapshot;
import jsonic.view.snapshot.PlayRenderSnapshot;

/** A phase of the game. It sees the Controller only through IControllerForModel and IControllerForView. */
public abstract class State {

    protected final IControllerForView controllerForView;
    protected final IControllerForModel controllerForModel;
    protected final StateManager stateManager;

    protected State(IControllerForView controllerForView, IControllerForModel controllerForModel, StateManager stateManager) {
        this.controllerForView = controllerForView;
        this.controllerForModel = controllerForModel;
        this.stateManager = stateManager;
    }

    public abstract void update(InputSnapshot input);

    public abstract IRenderSnapshot buildSnapshot();

    // for the states that show the level
    protected PlayRenderSnapshot buildPlaySnapshot() {
        Level level = controllerForModel.getLevel();
        return new PlayRenderSnapshot(
            level.getPlayer(),
            level.getItems(),
            level.getEnemies(),
            level.getTileMap(),
            level.getLoops(),
            level.getConfig(),
            controllerForView.getCameraX(),
            controllerForView.getCameraY(),
            level.getRingCount(),
            level.getScore(),
            level.getLives(),
            level.getTimeFrames(),
            level.getTileMap().isDebugMode(),
            controllerForView.getCurrentFPS(),
            level.isTimeOver()
        );
    }
}
