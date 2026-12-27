package dev.keystone.loader.launch;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** {@code --gameDir} is the game directory, not the process working directory. */
class KeystoneLauncherTest {
    @Test void readsGameDirArgument() {
        assertEquals("/inst", KeystoneLauncher.gameDirArgument(new String[]{
                "--username", "Dev", "--gameDir", "/inst", "--version", "26.3"}));
        assertEquals("/inst", KeystoneLauncher.gameDirArgument(new String[]{"--gameDir=/inst"}));
        assertNull(KeystoneLauncher.gameDirArgument(new String[]{"--gameDir"}));
        assertNull(KeystoneLauncher.gameDirArgument(new String[]{"nogui"}));
        assertNull(KeystoneLauncher.gameDirArgument(null));
    }
}
