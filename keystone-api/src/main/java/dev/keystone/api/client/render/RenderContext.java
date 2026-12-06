package dev.keystone.api.client.render;

import dev.keystone.api.Identifier;
import dev.keystone.api.item.ItemStack;

/**
 * Draws extra things for a block entity or entity. Coordinates are in blocks: for a block entity the origin is the
 * block's lower north-west corner, for an entity it is the entity's feet. Calls can be chained; {@link #push()} and
 * {@link #pop()} save and restore the transform. On 26.x Keystone records the calls during the render-state pass and
 * replays them in the submit pass, so a renderer is version independent.
 */
public interface RenderContext {
    /** Saves the transform. @return this */ RenderContext push();
    /** Restores the last saved transform. @return this */ RenderContext pop();
    /** @param x blocks @param y blocks @param z blocks @return this */ RenderContext translate(double x, double y, double z);
    /** @param x factor @param y factor @param z factor @return this */ RenderContext scale(float x, float y, float z);
    /** @param degrees around X @return this */ RenderContext rotateX(float degrees);
    /** @param degrees around Y @return this */ RenderContext rotateY(float degrees);
    /** @param degrees around Z @return this */ RenderContext rotateZ(float degrees);
    /** Draws an item as on an item frame, centred on the origin, half a block wide. @param stack the stack @return this */ RenderContext item(ItemStack stack);
    /** @param item item id @return this */ RenderContext item(Identifier item);
    /** Draws a block's default state as a full block from the origin to (1, 1, 1). @param block block id @return this */ RenderContext block(Identifier block);
    /**
     * Draws text facing the camera's direction at render time, centred on the origin; one unit of height is 1/64 of
     * a block unless scaled.
     * @param text the text
     * @param argb colour (0xFFRRGGBB)
     * @return this
     */
    RenderContext text(String text, int argb);
    /** @return the frame's partial tick (0 to 1) */ float partialTick();
    /** @return world game time in ticks */ long gameTime();
}
