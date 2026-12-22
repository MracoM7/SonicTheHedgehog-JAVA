package jsonic.view.snapshot;

import jsonic.view.IRenderSnapshot;

/** Snapshot of the results screen: first over the frozen level, then over black. */
public final class LevelCompleteRenderSnapshot implements IRenderSnapshot {

    public final PlayRenderSnapshot gameSnapshot;
    public final boolean showWorld; // false: black background

    public final int timeBonus;
    public final int ringBonus;
    public final int finalScore;

    public LevelCompleteRenderSnapshot(PlayRenderSnapshot gameSnapshot, boolean showWorld,
                                        int timeBonus, int ringBonus, int finalScore) {
        this.gameSnapshot = gameSnapshot;
        this.showWorld = showWorld;
        this.timeBonus = timeBonus;
        this.ringBonus = ringBonus;
        this.finalScore = finalScore;
    }
}
