package dev.mpytester.flash;

/** Receives feedback while a board is being flashed. Callbacks arrive on a background thread. */
public interface FlashListener {

    /** Steps of the flashing workflow, in execution order. */
    enum Step { PREPARING_TOOLS, DETECTING_CHIP, ERASING, WRITING }

    void onStep(Step step);

    /** A raw output line of the underlying tools. */
    void onLog(String line);

    /** Progress of the current step, between 0.0 and 1.0. */
    void onProgress(double fraction);
}
