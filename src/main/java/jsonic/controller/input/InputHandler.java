package jsonic.controller.input;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import jsonic.model.input.InputSnapshot;

/**
 * Turns the keyboard events into flags, read once per frame by snapshot().
 * Movement keys stay true while held; ESC, ENTER, T, M and the menu arrows
 * are true for one frame only.
 */
public class InputHandler implements KeyListener {

    // held keys
    private boolean spacePressed;
    private boolean leftPressed;
    private boolean rightPressed;
    private boolean upPressed;
    private boolean downPressed;

    // single presses, cleared by snapshot()
    private boolean escapePressed;
    private boolean enterPressed;
    private boolean debugPressed;
    private boolean mutePressed;
    private boolean upJustPressedFlag;
    private boolean downJustPressedFlag;

    // event thread

    @Override
    public void keyTyped(KeyEvent e) {}

    @Override
    public synchronized void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_SPACE) spacePressed = true;
        if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) leftPressed = true;
        if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) rightPressed = true;
        if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP) {
            // the key repeat of the system would move the menu cursor more than once
            if (!upPressed) upJustPressedFlag = true;
            upPressed = true;
        }
        if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN) {
            if (!downPressed) downJustPressedFlag = true;
            downPressed = true;
        }
        if (code == KeyEvent.VK_ESCAPE) escapePressed = true;
        if (code == KeyEvent.VK_ENTER) enterPressed = true;
        if (code == KeyEvent.VK_T) debugPressed = true;
        if (code == KeyEvent.VK_M) mutePressed = true;
    }

    @Override
    public synchronized void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_SPACE) spacePressed = false;
        if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) leftPressed = false;
        if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) rightPressed = false;
        if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP) upPressed = false;
        if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN) downPressed = false;
    }

    // game loop thread

    /** Copies the keys and clears the single presses. Synchronized, so no key press is lost. */
    public synchronized InputSnapshot snapshot() {
        InputSnapshot snap = new InputSnapshot(
            spacePressed,
            leftPressed,
            rightPressed,
            upPressed,
            downPressed,
            escapePressed,
            enterPressed,
            debugPressed,
            mutePressed,
            upJustPressedFlag,
            downJustPressedFlag
        );
        escapePressed = false;
        enterPressed = false;
        debugPressed = false;
        mutePressed = false;
        upJustPressedFlag = false;
        downJustPressedFlag = false;
        return snap;
    }
}
