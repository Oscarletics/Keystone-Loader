package net.minecraftforge.network;

import java.util.function.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.simple.SimpleChannel;
public class NetworkRegistry {
    public static final String ABSENT = "ABSENT \uD83E\uDD14", ACCEPTVANILLA = "ALLOWVANILLA \uD83D\uDC93\uD83D\uDC93\uD83D\uDC93";
    public static SimpleChannel newSimpleChannel(ResourceLocation name, Supplier<String> version, Predicate<String> client, Predicate<String> server) { return new SimpleChannel(name); }
    public static class ChannelBuilder {
        private ResourceLocation name;
        public static ChannelBuilder named(ResourceLocation n) { ChannelBuilder b = new ChannelBuilder(); b.name = n; return b; }
        public ChannelBuilder networkProtocolVersion(Supplier<String> v) { return this; }
        public ChannelBuilder clientAcceptedVersions(Predicate<String> p) { return this; }
        public ChannelBuilder serverAcceptedVersions(Predicate<String> p) { return this; }
        public SimpleChannel simpleChannel() { return new SimpleChannel(name); }
    }
}
