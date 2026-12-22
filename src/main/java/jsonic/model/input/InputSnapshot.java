package jsonic.model.input;

/**
 * The keys for one frame. Movement keys are true while held; the other keys
 * ("JustPressed") are true only in the frame they are pressed.
 */
public final class InputSnapshot {

    // held
    public final boolean spacePressed;
    public final boolean leftPressed;
    public final boolean rightPressed;
    public final boolean upPressed;
    public final boolean downPressed;

    // just pressed
    public final boolean escapeJustPressed;
    public final boolean enterJustPressed;
    public final boolean debugJustPressed;
    public final boolean muteJustPressed;
    public final boolean upJustPressed;
    public final boolean downJustPressed;

    public InputSnapshot(
            boolean spacePressed,
            boolean leftPressed,
            boolean rightPressed,
            boolean upPressed,
            boolean downPressed,
            boolean escapeJustPressed,
            boolean enterJustPressed,
            boolean debugJustPressed,
            boolean muteJustPressed,
            boolean upJustPressed,
            boolean downJustPressed) {

        this.spacePressed = spacePressed;
        this.leftPressed = leftPressed;
        this.rightPressed = rightPressed;
        this.upPressed = upPressed;
        this.downPressed = downPressed;
        this.escapeJustPressed = escapeJustPressed;
        this.enterJustPressed = enterJustPressed;
        this.debugJustPressed = debugJustPressed;
        this.muteJustPressed = muteJustPressed;
        this.upJustPressed = upJustPressed;
        this.downJustPressed = downJustPressed;
    }
}
