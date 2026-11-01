package dev.keystone.api.command;

/** Command registration (skeleton; argument types arrive in phase 2). */
public interface Commands {
    /**
     * @param name literal root, e.g. {@code glow}
     * @param executor handler; return value is the result code
     */
    void register(String name, CommandExecutor executor);
    /** Handler. */
    @FunctionalInterface
    interface CommandExecutor {
        /**
         * @param source who ran it
         * @param args raw arguments after the name
         * @return result, 1 on success
         */
        int run(CommandSource source, String[] args);
    }
}
