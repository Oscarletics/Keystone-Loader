package dev.keystone.api.client.render;

import dev.keystone.api.Identifier;
import dev.keystone.api.spi.KeystoneRuntime;

/**
 * Client rendering hooks. Call from a {@code ClientModInitializer}.
 * <pre>{@code
 * Rendering.blockEntity(Identifier.parse("glowberries:glow_jar"), (be, ctx) ->
 *     ctx.translate(0.5, 1.2, 0.5).rotateY(ctx.gameTime() * 4).item(Identifier.parse("glowberries:glow_pie")));
 * Rendering.itemTint(Identifier.parse("glowberries:glow_pie"), (stack, layer) -> 0x66FF88);
 * Rendering.blockLayer(Identifier.parse("glowberries:glow_lamp"), RenderLayer.TRANSLUCENT);
 * }</pre>
 */
public final class Rendering {
    private Rendering() {}

    /**
     * Draws extra things for a block with a Keystone block entity, every frame it is visible.
     * @param block the block id
     * @param renderer the renderer
     */
    public static void blockEntity(Identifier block, BlockEntityRenderer renderer) { KeystoneRuntime.get().registerBlockEntityRenderer(block, renderer); }

    /**
     * Draws extra things after a Keystone entity renders (several hooks per type are allowed).
     * @param entityType the entity type id
     * @param hook the hook
     */
    public static void entity(Identifier entityType, EntityRenderHook hook) { KeystoneRuntime.get().registerEntityRenderHook(entityType, hook); }

    /**
     * Registers an item model property for every item. 1.20.1/1.21.1 models use it as an override predicate
     * ({@code "predicate": {"glowberries:charge": 0.5}}); 26.x item definitions use
     * {@code "property": "keystone:property", "id": "glowberries:charge"} in a {@code range_dispatch}.
     * @param id property id
     * @param property the value
     */
    public static void itemProperty(Identifier id, ItemProperty property) { KeystoneRuntime.get().registerItemProperty(id, property); }

    /**
     * Colours an item's tinted model layers ({@code tintindex} in the model). On 26.x the item definition names the
     * tint source {@code {"type": "keystone:tint"}} for each tinted layer.
     * @param item item id
     * @param tint the colour
     */
    public static void itemTint(Identifier item, ItemTint tint) { KeystoneRuntime.get().registerItemTint(item, tint); }

    /**
     * Colours a block's tinted faces ({@code tintindex} in the block model).
     * @param block block id
     * @param tint the colour
     */
    public static void blockTint(Identifier block, BlockTint tint) { KeystoneRuntime.get().registerBlockTint(block, tint); }

    /**
     * Sets how a block is drawn. 26.x picks the layer from the textures itself, so this only matters on 1.20.1/1.21.1
     * (Keystone already uses CUTOUT for {@code GLASS} and {@code PLANT} materials there).
     * @param block block id
     * @param layer the layer
     */
    public static void blockLayer(Identifier block, RenderLayer layer) { KeystoneRuntime.get().setBlockRenderLayer(block, layer); }
}
