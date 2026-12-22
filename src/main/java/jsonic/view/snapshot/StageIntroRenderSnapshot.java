package jsonic.view.snapshot;

import jsonic.view.IRenderSnapshot;

/** Snapshot of the act title card: first over black, then over the frozen level. */
public final class StageIntroRenderSnapshot implements IRenderSnapshot {

    public final PlayRenderSnapshot gameSnapshot;
    public final boolean showWorld; // false: black background

    public StageIntroRenderSnapshot(PlayRenderSnapshot gameSnapshot, boolean showWorld) {
        this.gameSnapshot = gameSnapshot;
        this.showWorld = showWorld;
    }
}
