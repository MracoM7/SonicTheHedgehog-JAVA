package jsonic.view.snapshot;

import jsonic.view.IRenderSnapshot;

/** Snapshot of the title screen. */
public final class MenuRenderSnapshot implements IRenderSnapshot {
    private final int selectedOption;
    private final int animTimer;

    public MenuRenderSnapshot(int selectedOption, int animTimer) {
        this.selectedOption = selectedOption;
        this.animTimer      = animTimer;
    }

    public int getSelectedOption() { return selectedOption; }

    /** Frames since the menu opened, for the blinking text. */
    public int getAnimTimer() { return animTimer; }
}
