package com.example.mymod;

import dev.keystone.api.Mod;
import dev.keystone.api.ModContext;
import dev.keystone.api.ModInitializer;
import dev.keystone.api.item.CreativeTabs;
import dev.keystone.api.item.Food;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.registry.Registries;
import dev.keystone.api.registry.RegistryRef;
import dev.keystone.api.text.Color;
import dev.keystone.api.text.Text;

/** Your mod's entrypoint (named in keystone.mod.json). */
@Mod("mymod")
public final class MyMod implements ModInitializer {
    static RegistryRef<Item> ruby;

    @Override
    public void init(ModContext ctx) {
        // A new item: mymod:ruby_apple (texture: assets/mymod/textures/item/ruby_apple.png, optional)
        ruby = Registries.items().register("ruby_apple",
                ItemDefinition.builder().food(Food.of(6, 0.8f)).tab(CreativeTabs.FOOD).build());

        // A command: /hello
        ctx.commands().register("hello", (source, args) -> {
            source.reply(Text.literal("Hello from My Mod!").color(Color.GREEN));
            return 1;
        });

        ctx.logger().info("My Mod loaded on Minecraft {}", ctx.features().gameVersion());
    }
}
