package dev.keystone.api.log;

/** Minimal logging facade, backed by the game's logger. */
public interface Logger {
    /**
     * @param msg message; {@code {}} placeholders are replaced by args
     * @param args arguments
     */
    void info(String msg, Object... args);
    /**
     * @param msg message
     * @param args arguments
     */
    void warn(String msg, Object... args);
    /**
     * @param msg message
     * @param args arguments
     */
    void error(String msg, Object... args);
    /**
     * @param msg message
     * @param args arguments
     */
    void debug(String msg, Object... args);
}
