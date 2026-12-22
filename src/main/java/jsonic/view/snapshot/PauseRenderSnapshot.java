package jsonic.view.snapshot;

import jsonic.view.IRenderSnapshot;

/** Snapshot of the pause menu: the frozen level plus the menu state. */
public final class PauseRenderSnapshot implements IRenderSnapshot {

    public final PlayRenderSnapshot gameSnapshot;
    public final int pauseFrames; // for the blinking "PAUSA"
    public final int selectedOption; // PauseState.OPTION_*

    public PauseRenderSnapshot(PlayRenderSnapshot gameSnapshot, int pauseFrames, int selectedOption) {
        this.gameSnapshot = gameSnapshot;
        this.pauseFrames = pauseFrames;
        this.selectedOption = selectedOption;
    }
}
