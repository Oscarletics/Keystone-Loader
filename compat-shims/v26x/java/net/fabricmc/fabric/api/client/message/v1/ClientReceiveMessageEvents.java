package net.fabricmc.fabric.api.client.message.v1;

import com.mojang.authlib.GameProfile;
import java.time.Instant;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;

/**
 * Messages the client receives. Chat: player messages (signed message and sender are null for disguised chat).
 * Game: system and overlay messages.
 */
public final class ClientReceiveMessageEvents {
    private ClientReceiveMessageEvents() {}
    public static final Event<AllowChat> ALLOW_CHAT = EventFactory.createArrayBacked(AllowChat.class,
        ls -> (m, s, p, b, t) -> { for (AllowChat l : ls) if (!l.allowReceiveChatMessage(m, s, p, b, t)) return false; return true; });
    public static final Event<AllowGame> ALLOW_GAME = EventFactory.createArrayBacked(AllowGame.class,
        ls -> (m, o) -> { for (AllowGame l : ls) if (!l.allowReceiveGameMessage(m, o)) return false; return true; });
    public static final Event<ModifyGame> MODIFY_GAME = EventFactory.createArrayBacked(ModifyGame.class,
        ls -> (m, o) -> { for (ModifyGame l : ls) m = l.modifyReceivedGameMessage(m, o); return m; });
    public static final Event<Chat> CHAT = EventFactory.createArrayBacked(Chat.class,
        ls -> (m, s, p, b, t) -> { for (Chat l : ls) l.onReceiveChatMessage(m, s, p, b, t); });
    public static final Event<Game> GAME = EventFactory.createArrayBacked(Game.class,
        ls -> (m, o) -> { for (Game l : ls) l.onReceiveGameMessage(m, o); });
    public static final Event<ChatCanceled> CHAT_CANCELED = EventFactory.createArrayBacked(ChatCanceled.class,
        ls -> (m, s, p, b, t) -> { for (ChatCanceled l : ls) l.onReceiveChatMessageCanceled(m, s, p, b, t); });
    public static final Event<GameCanceled> GAME_CANCELED = EventFactory.createArrayBacked(GameCanceled.class,
        ls -> (m, o) -> { for (GameCanceled l : ls) l.onReceiveGameMessageCanceled(m, o); });

    @FunctionalInterface public interface AllowChat { boolean allowReceiveChatMessage(Component message, PlayerChatMessage signedMessage, GameProfile sender, ChatType.Bound params, Instant receptionTimestamp); }
    @FunctionalInterface public interface AllowGame { boolean allowReceiveGameMessage(Component message, boolean overlay); }
    @FunctionalInterface public interface ModifyGame { Component modifyReceivedGameMessage(Component message, boolean overlay); }
    @FunctionalInterface public interface Chat { void onReceiveChatMessage(Component message, PlayerChatMessage signedMessage, GameProfile sender, ChatType.Bound params, Instant receptionTimestamp); }
    @FunctionalInterface public interface Game { void onReceiveGameMessage(Component message, boolean overlay); }
    @FunctionalInterface public interface ChatCanceled { void onReceiveChatMessageCanceled(Component message, PlayerChatMessage signedMessage, GameProfile sender, ChatType.Bound params, Instant receptionTimestamp); }
    @FunctionalInterface public interface GameCanceled { void onReceiveGameMessageCanceled(Component message, boolean overlay); }
}
