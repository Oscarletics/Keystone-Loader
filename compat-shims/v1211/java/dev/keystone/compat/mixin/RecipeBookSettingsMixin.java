package dev.keystone.compat.mixin;

import com.google.common.base.CaseFormat;
import com.mojang.datafixers.util.Pair;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.stats.RecipeBookSettings;
import net.minecraft.world.inventory.RecipeBookType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge 1.21.1 RecipeBookSettings patch (CommonHooks.buildRecipeBookTypeTagFields): RecipeBookTypes added through
 * enumextensions.json get NBT keys {@code is<UpperCamelName>GuiOpen}/{@code ...FilteringCraftable}. Without them the
 * saved settings lack the modded type and RecipeBookSettings.replaceFrom throws while a player loads (dedicated
 * server: "Invalid player data" on the second join).
 */
@Mixin(RecipeBookSettings.class)
public abstract class RecipeBookSettingsMixin {
    private static final int KEYSTONE_VANILLA_BOOK_TYPES = 4;

    @Shadow @Final @Mutable private static Map<RecipeBookType, Pair<String, String>> TAG_FIELDS;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void keystone$extendedTagFields(CallbackInfo ci) {
        RecipeBookType[] all = RecipeBookType.values();
        if (all.length <= KEYSTONE_VANILLA_BOOK_TYPES) return;
        Map<RecipeBookType, Pair<String, String>> m = new HashMap<>(TAG_FIELDS);
        for (RecipeBookType type : all) {
            if (type.ordinal() < KEYSTONE_VANILLA_BOOK_TYPES) continue;
            String name = CaseFormat.UPPER_UNDERSCORE.to(CaseFormat.UPPER_CAMEL, type.name());
            m.put(type, Pair.of("is" + name + "GuiOpen", "is" + name + "FilteringCraftable"));
        }
        TAG_FIELDS = Map.copyOf(m);
    }
}
