package dev.keystone.api.client.render;

import dev.keystone.api.entity.Entity;

/** Extra rendering after a Keystone entity (mob or projectile) draws; see {@link Rendering#entity}. */
public interface EntityRenderHook {
    /**
     * @param entity the client-side entity
     * @param ctx what to draw (origin at the entity's feet, not rotated with the body)
     */
    void render(Entity entity, RenderContext ctx);
}
