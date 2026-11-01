package dev.keystone.api.command;

import dev.keystone.api.entity.Player;
import dev.keystone.api.text.Text;

/** Who ran a command. */
public interface CommandSource {
    /**
     * @return the player, or null for console/command blocks
     */ Player player();
    /**
     * @param msg feedback
     */ void reply(Text msg);
    /**
     * @param level 0-4
     * @return whether permitted
     */ boolean hasPermission(int level);
}
