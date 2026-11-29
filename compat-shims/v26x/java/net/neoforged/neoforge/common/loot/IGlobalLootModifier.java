package net.neoforged.neoforge.common.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Function;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** NeoForge 26.x global loot modifier: data/<ns>/loot_modifiers/*.json, listed in loot_modifiers/global_loot_modifiers.json, applied by priority. */
public interface IGlobalLootModifier {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Codec<IGlobalLootModifier> DIRECT_CODEC = ((Codec<MapCodec<? extends IGlobalLootModifier>>) (Codec) NeoForgeRegistries.GLOBAL_LOOT_MODIFIER_SERIALIZERS.byNameCodec()).dispatch(IGlobalLootModifier::codec, Function.identity());
    int DEFAULT_PRIORITY = 1000;
    ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context);
    MapCodec<? extends IGlobalLootModifier> codec();
    int priority();
}
