package com.example.glowberries;

import dev.keystone.api.ClientModInitializer;
import dev.keystone.api.ModContext;

/** Client entrypoint: runs only in the game client, after the common {@link GlowBerries} init. */
public final class GlowBerriesClient implements ClientModInitializer {
    @Override
    public void initClient(ModContext ctx) {
        ctx.logger().info("Glow Berries client ready (side={}, textures/models/lang come from this jar's assets/)", ctx.side());
    }
}
