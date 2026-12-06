package dev.keystone.api.client.render;

import dev.keystone.api.block.BlockEntity;

/** Extra rendering for a block that has a Keystone block entity; see {@link Rendering#blockEntity}. */
public interface BlockEntityRenderer {
    /**
     * Called every frame the block is visible.
     * @param blockEntity the client-side block entity (its synced {@code data()} is readable)
     * @param ctx what to draw
     */
    void render(BlockEntity blockEntity, RenderContext ctx);
}
