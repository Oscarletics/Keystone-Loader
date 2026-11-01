package dev.keystone.compat.forge;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
/** Client side of SimpleChannel (only loaded on the client). */
public final class ForgeClientNet {
    private ForgeClientNet() {}
    public static void listen(SimpleChannel ch, ResourceLocation name) {
        ClientPlayNetworking.registerGlobalReceiver(name, (mc, h, buf, sender) -> ch.handle(buf, new NetworkEvent.Context(NetworkDirection.PLAY_TO_CLIENT, null, mc, h.getConnection())));
    }
    public static void send(ResourceLocation name, FriendlyByteBuf buf) { ClientPlayNetworking.send(name, buf); }
}
