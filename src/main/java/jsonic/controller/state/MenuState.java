package jsonic.controller.state;

import jsonic.controller.IControllerForModel;
import jsonic.controller.IControllerForView;
import jsonic.model.input.InputSnapshot;
import jsonic.utils.LevelRegistry;
import jsonic.view.IRenderSnapshot;
import jsonic.view.audio.AudioManager;
import jsonic.view.snapshot.MenuRenderSnapshot;

/** Title screen: choose the level with Up/Down and start it with Enter. */
public class MenuState extends State {

    private int selectedOption = 0; // index in LevelRegistry.ALL
    private int animTimer = 0; // for the blinking text

    public MenuState(IControllerForView controllerForView, IControllerForModel controllerForModel, StateManager stateManager) {
        super(controllerForView, controllerForModel, stateManager);
        AudioManager.playMusic(LevelRegistry.LEVEL_01.musicPath); // same music as the first level
    }

    @Override
    public void update(InputSnapshot input) {
        animTimer++;

        int optionCount = LevelRegistry.ALL.length;
        if (input.upJustPressed) {
            selectedOption = (selectedOption - 1 + optionCount) % optionCount;
        }
        if (input.downJustPressed) {
            selectedOption = (selectedOption + 1) % optionCount;
        }

        if (input.muteJustPressed) {
            AudioManager.toggleMuted();
        }

        if (input.enterJustPressed) {
            AudioManager.playSfx("menu_select");
            controllerForModel.setLevelConfig(LevelRegistry.ALL[selectedOption]);
            stateManager.setState(StateManager.STAGE_INTRO_STATE);
        }
    }

    @Override
    public IRenderSnapshot buildSnapshot() {
        return new MenuRenderSnapshot(selectedOption, animTimer);
    }
}
