package jsonic.view.snapshot;

import jsonic.view.IRenderSnapshot;

/** Snapshot of the game over screen: the frozen level with the GAME OVER text. */
public final class GameOverRenderSnapshot implements IRenderSnapshot {

    public final PlayRenderSnapshot gameSnapshot;

    public GameOverRenderSnapshot(PlayRenderSnapshot gameSnapshot) {
        this.gameSnapshot = gameSnapshot;
    }
}
