package dev.keystone.adapter.v1211;

import dev.keystone.loader.KeystoneLoader;
import java.lang.reflect.Proxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Watches Farmer's Delight {@code HideBlockBreakProgressMixin}: breaking a canvas rug must not draw the crack
 * overlay, and breaking a normal block still must. Enabled with {@code -Pkeystone.fdBreak=true}.
 */
final class FdBreakClientSmoke {
    static final boolean ENABLED = Boolean.getBoolean("keystone.fdBreak");
    private static final BlockPos RUG = new BlockPos(0, -60, 3);
    private static final BlockPos PLANKS = new BlockPos(1, -60, 3);
    private FdBreakClientSmoke() {}

    static void setUp(Minecraft mc) {
        String[] cmds = {
                "time set noon",
                "fill -2 -60 1 3 -57 5 minecraft:air",
                "fill -2 -61 1 3 -61 5 minecraft:smooth_stone",
                "setblock 0 -60 3 farmersdelight:canvas_rug",
                "setblock 1 -60 3 minecraft:oak_planks",
                "effect give @s minecraft:night_vision 30 0 true",
                "tp @s 0.5 -59.2 0.5 0 55"
        };
        for (String c : cmds) {
            KeystoneLoader.log("CLIENT-SMOKE /" + c);
            ClientSmoke.runWorldCommandPublic(mc, c);
        }
    }

    /** Keep the crack stage visible until the screenshot. 0-9, and -1 clears it. */
    static void showProgress(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        int id = mc.player.getId();
        mc.level.destroyBlockProgress(id, RUG, 8);
        mc.level.destroyBlockProgress(id + 1, PLANKS, 8);
    }

    static void check(Minecraft mc) {
        BlockState rug = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("farmersdelight:canvas_rug")).defaultBlockState();
        BlockState planks = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("minecraft:oak_planks")).defaultBlockState();
        BlockRenderDispatcher renderer = mc.getBlockRenderer();
        int rugCalls = consumerCalls(renderer, rug, RUG, mc.level);
        int plankCalls = consumerCalls(renderer, planks, PLANKS, mc.level);
        ClientSmoke.checkPublic("canvas rug break overlay wrote no vertices (calls=" + rugCalls + ")", rugCalls == 0);
        ClientSmoke.checkPublic("oak planks break overlay still draws (calls=" + plankCalls + ")", plankCalls > 0);
        String rugHere = mc.level == null ? "no level" : String.valueOf(mc.level.getBlockState(RUG));
        ClientSmoke.checkPublic("canvas rug is placed: " + rugHere, rugHere.contains("canvas_rug"));
        Compat.screenshot(mc);
        KeystoneLoader.log("CLIENT-SMOKE screenshot taken (fd canvas rug break progress)");
    }

    private static int consumerCalls(BlockRenderDispatcher renderer, BlockState state, BlockPos pos, net.minecraft.world.level.BlockAndTintGetter level) {
        int[] calls = {0};
        VertexConsumer consumer = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(), new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
            calls[0]++;
            Class<?> ret = method.getReturnType();
            if (ret == VertexConsumer.class) return proxy;
            if (ret == boolean.class) return false;
            if (ret == int.class) return 0;
            if (ret == float.class) return 0f;
            if (ret == long.class) return 0L;
            return null;
        });
        try {
            renderer.renderBreakingTexture(state, pos, level, new PoseStack(), consumer);
        } catch (Throwable t) {
            KeystoneLoader.log("CLIENT-SMOKE break render " + state.getBlock() + " threw after " + calls[0] + " consumer calls: " + t.getClass().getSimpleName());
        }
        return calls[0];
    }
}
