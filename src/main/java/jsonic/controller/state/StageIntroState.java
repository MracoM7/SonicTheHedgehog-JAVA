package jsonic.controller.state;

import jsonic.controller.IControllerForModel;
import jsonic.controller.IControllerForView;
import jsonic.model.input.InputSnapshot;
import jsonic.view.IRenderSnapshot;
import jsonic.view.snapshot.StageIntroRenderSnapshot;

/** Act title card: first on black, then over the level, then the game starts. */
public class StageIntroState extends State {

    private static final int BLACK_PHASE_FRAMES = 60; // 1s on black
    private static final int DISPLAY_FRAMES = 120; // 2s in total

    private int introFrames = 0;

    public StageIntroState(IControllerForView controllerForView, IControllerForModel controllerForModel, StateManager stateManager) {
        super(controllerForView, controllerForModel, stateManager);
    }

    @Override
    public void update(InputSnapshot input) {
        introFrames++;
        if (introFrames >= DISPLAY_FRAMES) {
            stateManager.setState(StateManager.PLAY_STATE);
        }
    }

    @Override
    public IRenderSnapshot buildSnapshot() {
        boolean showWorld = introFrames >= BLACK_PHASE_FRAMES;
        return new StageIntroRenderSnapshot(buildPlaySnapshot(), showWorld);
    }
}
