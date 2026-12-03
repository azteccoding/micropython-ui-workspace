package dev.mpytester.ui.viewmodel;

import dev.mpytester.terminal.KeyMapper;
import dev.mpytester.terminal.TerminalBuffer;
import dev.mpytester.terminal.Utf8StreamDecoder;
import dev.mpytester.ui.viewmodel.DeviceViewModel.ConnectionState;

/**
 * The interactive MicroPython prompt: feeds what the board sends into a {@link TerminalBuffer}
 * and forwards the user's key strokes to the board. All methods run on the UI thread.
 */
public final class ReplViewModel {

    /** Sent right after connecting: a bare Enter. */
    static final String WAKE_UP_PROMPT = "\r";

    private final DeviceViewModel device;
    private final TerminalBuffer terminal = new TerminalBuffer();
    private final Utf8StreamDecoder decoder = new Utf8StreamDecoder();
    private Runnable screenListener = () -> { };

    public ReplViewModel(DeviceViewModel device) {
        this.device = device;
        device.setDataListener(this::onDataReceived);
        // A board that is already running stays silent after connecting; an empty line makes
        // MicroPython print its prompt again so the user immediately sees ">>>".
        device.stateProperty().addListener((observable, previous, current) -> {
            if (current == ConnectionState.CONNECTED) {
                device.send(WAKE_UP_PROMPT);
            }
        });
    }

    public TerminalBuffer terminal() {
        return terminal;
    }

    /** Registers the callback invoked whenever the terminal content changes. */
    public void setScreenListener(Runnable listener) {
        this.screenListener = listener;
    }

    private void onDataReceived(byte[] data) {
        terminal.write(decoder.decode(data));
        screenListener.run();
    }

    /** Sends raw terminal input (already mapped by {@link KeyMapper}) to the board. */
    public void sendInput(String input) {
        device.send(input);
    }

    /** Ctrl-C: interrupts the running program and returns to the prompt. */
    public void interrupt() {
        device.send(KeyMapper.INTERRUPT);
    }

    /** Ctrl-D: restarts the MicroPython interpreter without resetting the hardware. */
    public void softReset() {
        device.send(KeyMapper.SOFT_RESET);
    }

    public void hardReset() {
        device.hardReset();
    }

    public void paste(String clipboardText) {
        if (clipboardText != null && !clipboardText.isEmpty()) {
            device.send(KeyMapper.forPastedText(clipboardText));
        }
    }
}
