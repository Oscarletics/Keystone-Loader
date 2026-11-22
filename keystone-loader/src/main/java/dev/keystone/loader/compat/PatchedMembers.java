package dev.keystone.loader.compat;

import java.util.HashMap;
import java.util.Map;
import org.objectweb.asm.tree.*;

/** Points a NeoForge mod's uses of fields NeoForge patches into vanilla classes at Keystone's replacements (Mojang names, before remapping). */
final class PatchedMembers {
    private static final Map<String, String> FIELDS = new HashMap<>();
    static {
        FIELDS.put("net/minecraft/world/item/crafting/Ingredient.LIST_CODEC", "dev/keystone/compat/neoforge/Patched.INGREDIENT_LIST_CODEC");
        FIELDS.put("net/minecraft/world/item/crafting/Ingredient.LIST_CODEC_NONEMPTY", "dev/keystone/compat/neoforge/Patched.INGREDIENT_LIST_CODEC_NONEMPTY");
    }
    private static final Map<String, String> STATICS = new HashMap<>();
    static {
        STATICS.put("net/minecraft/client/renderer/item/ItemProperties.register(Lnet/minecraft/world/item/Item;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/renderer/item/ItemPropertyFunction;)V", "dev/keystone/compat/neoforge/ClientPatched.registerItemProperty");
        STATICS.put("net/minecraft/client/renderer/ItemBlockRenderTypes.setRenderLayer(Lnet/minecraft/world/level/block/Block;Lnet/minecraft/client/renderer/RenderType;)V", "dev/keystone/compat/neoforge/ClientPatched.setRenderLayer");
        STATICS.put("net/minecraft/client/renderer/ItemBlockRenderTypes.setRenderLayer(Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/client/renderer/RenderType;)V", "dev/keystone/compat/neoforge/ClientPatched.setRenderLayer");
        for (String t : new String[] {"BlockTags", "ItemTags", "EntityTypeTags", "FluidTags", "BiomeTags", "DamageTypeTags", "EnchantmentTags", "StructureTags", "PoiTypeTags", "GameEventTags", "BannerPatternTags", "InstrumentTags", "PaintingVariantTags", "CatVariantTags", "FlatLevelGeneratorPresetTags", "WorldPresetTags"})
            STATICS.put("net/minecraft/tags/" + t + ".create(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/tags/TagKey;", "dev/keystone/compat/neoforge/Patched.tag" + t);
        STATICS.put("net/minecraft/commands/synchronization/ArgumentTypeInfos.registerByClass(Ljava/lang/Class;Lnet/minecraft/commands/synchronization/ArgumentTypeInfo;)Lnet/minecraft/commands/synchronization/ArgumentTypeInfo;", "dev/keystone/compat/neoforge/Patched.registerArgumentByClass");
        STATICS.put("net/minecraft/world/item/CreativeModeTab.builder()Lnet/minecraft/world/item/CreativeModeTab$Builder;", "dev/keystone/compat/neoforge/Patched.creativeTabBuilder");
    }
    /** VIRTUALS value for a no-argument method answered with null (the receiver is dropped). */
    private static final String NULL_RESULT = "=null";
    /** Instance methods NeoForge adds; redirected to statics taking the receiver first. */
    private static final Map<String, String> VIRTUALS = new HashMap<>();
    static {
        String b = "net/minecraft/world/item/CreativeModeTab$Builder", bd = "L" + b + ";";
        for (String n : new String[] {"withTabsBefore", "withTabsAfter"}) {
            VIRTUALS.put(b + "." + n + "([Lnet/minecraft/resources/ResourceKey;)" + bd, "dev/keystone/compat/neoforge/Patched." + n);
            VIRTUALS.put(b + "." + n + "([Lnet/minecraft/resources/ResourceLocation;)" + bd, "dev/keystone/compat/neoforge/Patched." + n);
        }
        VIRTUALS.put(b + ".withSearchBar()" + bd, "dev/keystone/compat/neoforge/Patched.withSearchBar");
        STATICS.put("net/minecraft/world/level/block/ComposterBlock.getValue(Lnet/minecraft/world/item/ItemStack;)F", "dev/keystone/compat/neoforge/Patched.compostValue");
        VIRTUALS.put("net/minecraft/world/item/alchemy/PotionBrewing.getRecipes()Ljava/util/List;", "dev/keystone/compat/neoforge/Patched.brewingRecipes");
        VIRTUALS.put("net/minecraft/world/item/Rarity.getStyleModifier()Ljava/util/function/UnaryOperator;", "dev/keystone/compat/neoforge/Patched.rarityStyle");
        VIRTUALS.put("net/minecraft/world/level/block/entity/BlockEntity$DataComponentInput.getOrDefault(Ljava/util/function/Supplier;Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.inputGetOrDefault@java/lang/Object");
        VIRTUALS.put("net/minecraft/world/level/block/state/BlockState.isFertile(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z", "dev/keystone/compat/neoforge/Patched.isFertile");
        VIRTUALS.put("net/minecraft/world/level/block/state/BlockState.canSustainPlant(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/neoforged/neoforge/common/util/TriState;", "dev/keystone/compat/neoforge/Patched.canSustainPlant");
        VIRTUALS.put("net/minecraft/world/level/block/state/BlockState.canBeHydrated(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;Lnet/minecraft/core/BlockPos;)Z", "dev/keystone/compat/neoforge/Patched.canBeHydrated");
        VIRTUALS.put("net/minecraft/world/item/ItemNameBlockItem.removeFromBlockToItemMap(Ljava/util/Map;Lnet/minecraft/world/item/Item;)V", "dev/keystone/compat/neoforge/Patched.removeFromBlockToItemMap");
        VIRTUALS.put("net/minecraft/world/item/BlockItem.removeFromBlockToItemMap(Ljava/util/Map;Lnet/minecraft/world/item/Item;)V", "dev/keystone/compat/neoforge/Patched.removeFromBlockToItemMap");
        VIRTUALS.put("net/minecraft/client/resources/model/BakedModel.getQuads(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)Ljava/util/List;", "dev/keystone/compat/neoforge/ClientPatched.getQuads");
        VIRTUALS.put("net/minecraft/client/resources/model/BakedModel.getRenderPasses(Lnet/minecraft/world/item/ItemStack;Z)Ljava/util/List;", "dev/keystone/compat/neoforge/ClientPatched.getRenderPasses");
        VIRTUALS.put("net/minecraft/client/resources/model/BakedModel.getParticleIcon(Lnet/neoforged/neoforge/client/model/data/ModelData;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;", "dev/keystone/compat/neoforge/ClientPatched.getParticleIcon");
        VIRTUALS.put("net/minecraft/client/gui/GuiGraphics.renderComponentTooltipFromElements(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/world/item/ItemStack;)V", "dev/keystone/compat/neoforge/ClientPatched.renderComponentTooltipFromElements");
        VIRTUALS.put("net/minecraft/client/resources/model/BakedModel.applyTransform(Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Z)Lnet/minecraft/client/resources/model/BakedModel;", "dev/keystone/compat/neoforge/ClientPatched.applyTransform");
        VIRTUALS.put("net/minecraft/world/item/DyeColor.getTag()Lnet/minecraft/tags/TagKey;", "dev/keystone/compat/neoforge/Patched.dyeTag");
        VIRTUALS.put("net/minecraft/world/item/DyeColor.getDyedTag()Lnet/minecraft/tags/TagKey;", "dev/keystone/compat/neoforge/Patched.dyedTag");
        VIRTUALS.put(b + ".withSearchBar(I)" + bd, "dev/keystone/compat/neoforge/Patched.withSearchBar");
        VIRTUALS.put("net/minecraft/world/level/block/entity/BlockEntityType.getValidBlocks()Ljava/util/Set;", "dev/keystone/compat/neoforge/Patched.getValidBlocks");
        String pl = "(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V";
        for (String o : new String[] {"net/minecraft/server/network/ServerGamePacketListenerImpl", "net/minecraft/server/network/ServerCommonPacketListenerImpl"})
            VIRTUALS.put(o + ".send" + pl, "dev/keystone/compat/neoforge/Patched.send");
        for (String o : new String[] {"net/minecraft/client/multiplayer/ClientPacketListener", "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl"})
            VIRTUALS.put(o + ".send" + pl, "dev/keystone/compat/neoforge/ClientPatched.send");
        for (String arg : new String[] {"Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;", "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;", "Lnet/minecraft/resources/ResourceLocation;"}) {
            for (String o : new String[] {"net/minecraft/server/network/ServerGamePacketListenerImpl", "net/minecraft/server/network/ServerCommonPacketListenerImpl"})
                VIRTUALS.put(o + ".hasChannel(" + arg + ")Z", "dev/keystone/compat/neoforge/Patched.hasChannel");
            for (String o : new String[] {"net/minecraft/client/multiplayer/ClientPacketListener", "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl"})
                VIRTUALS.put(o + ".hasChannel(" + arg + ")Z", "dev/keystone/compat/neoforge/ClientPatched.hasChannel");
        }
        for (String o : new String[] {"net/minecraft/world/entity/Entity", "net/minecraft/world/entity/LivingEntity", "net/minecraft/world/entity/player/Player", "net/minecraft/server/level/ServerPlayer"})
            VIRTUALS.put(o + ".getPersistentData()Lnet/minecraft/nbt/CompoundTag;", "dev/keystone/compat/neoforge/Patched.getPersistentData");
        for (String o : new String[] {"net/minecraft/world/level/Level", "net/minecraft/server/level/ServerLevel", "net/minecraft/client/multiplayer/ClientLevel"}) {
            VIRTUALS.put(o + ".invalidateCapabilities(Lnet/minecraft/core/BlockPos;)V", "dev/keystone/compat/neoforge/Patched.invalidateCapabilities@net/minecraft/world/level/Level");
            VIRTUALS.put(o + ".invalidateCapabilities(Lnet/minecraft/world/level/ChunkPos;)V", "dev/keystone/compat/neoforge/Patched.invalidateCapabilities@net/minecraft/world/level/Level");
        }
        // EntityType.Builder settings NeoForge names differently (vanilla: clientTrackingRange / updateInterval)
        String eb = "net/minecraft/world/entity/EntityType$Builder", ebd = "L" + eb + ";";
        VIRTUALS.put(eb + ".setTrackingRange(I)" + ebd, "dev/keystone/compat/neoforge/Patched.setTrackingRange");
        VIRTUALS.put(eb + ".setUpdateInterval(I)" + ebd, "dev/keystone/compat/neoforge/Patched.setUpdateInterval");
        VIRTUALS.put(eb + ".setShouldReceiveVelocityUpdates(Z)" + ebd, "dev/keystone/compat/neoforge/Patched.setShouldReceiveVelocityUpdates");
        // Item.Properties.component(Supplier<DataComponentType>, value) (NeoForge's IItemPropertiesExtensions)
        VIRTUALS.put("net/minecraft/world/item/Item$Properties.component(Ljava/util/function/Supplier;Ljava/lang/Object;)Lnet/minecraft/world/item/Item$Properties;", "dev/keystone/compat/neoforge/Patched.propertiesComponent");
        // Registry.addAlias (IRegistryExtension): Keystone keeps no id aliases yet
        for (String o : new String[] {"net/minecraft/core/Registry", "net/minecraft/core/WritableRegistry", "net/minecraft/core/MappedRegistry", "net/minecraft/core/DefaultedRegistry", "net/minecraft/core/DefaultedMappedRegistry"})
            for (String id : new String[] {"Lnet/minecraft/resources/ResourceLocation;", "Lnet/minecraft/resources/Identifier;"})
                VIRTUALS.put(o + ".addAlias(" + id + id + ")V", "dev/keystone/compat/neoforge/Patched.addAlias@net/minecraft/core/Registry");
        // fluid types (26.x adapter: FluidTypes; NeoForge patches getFluidType() into Fluid and FluidState)
        for (String o : new String[] {"net/minecraft/world/level/material/Fluid", "net/minecraft/world/level/material/FlowingFluid", "net/minecraft/world/level/material/WaterFluid", "net/minecraft/world/level/material/LavaFluid"})
            VIRTUALS.put(o + ".getFluidType()Lnet/neoforged/neoforge/fluids/FluidType;", "dev/keystone/compat/neoforge/FluidTypes.of@net/minecraft/world/level/material/Fluid");
        VIRTUALS.put("net/minecraft/world/level/material/FluidState.getFluidType()Lnet/neoforged/neoforge/fluids/FluidType;", "dev/keystone/compat/neoforge/FluidTypes.ofState");
        // capabilities on vanilla objects; value "target@receiver" types the receiver as the base class
        String bc = "Lnet/neoforged/neoforge/capabilities/BlockCapability;", pos = "Lnet/minecraft/core/BlockPos;", st = "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;";
        for (String o : new String[] {"net/minecraft/world/level/Level", "net/minecraft/server/level/ServerLevel", "net/minecraft/client/multiplayer/ClientLevel"}) {
            VIRTUALS.put(o + ".getCapability(" + bc + pos + "Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.getCapability@net/minecraft/world/level/Level");
            VIRTUALS.put(o + ".getCapability(" + bc + pos + st + "Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.getCapability@net/minecraft/world/level/Level");
        }
        String ec = "Lnet/neoforged/neoforge/capabilities/EntityCapability;";
        for (String o : new String[] {"net/minecraft/world/entity/Entity", "net/minecraft/world/entity/LivingEntity", "net/minecraft/world/entity/player/Player", "net/minecraft/server/level/ServerPlayer"}) {
            VIRTUALS.put(o + ".getCapability(" + ec + "Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.getCapability@net/minecraft/world/entity/Entity");
            VIRTUALS.put(o + ".getCapability(" + ec + ")Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.getCapability@net/minecraft/world/entity/Entity");
            VIRTUALS.put(o + ".isMultipartEntity()Z", "dev/keystone/compat/neoforge/Patched.isMultipartEntity@net/minecraft/world/entity/Entity");
        }
        String ic = "Lnet/neoforged/neoforge/capabilities/ItemCapability;";
        VIRTUALS.put("net/minecraft/world/item/ItemStack.getCapability(" + ic + "Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.getCapability");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.getCapability(" + ic + ")Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.getCapability");
        VIRTUALS.put(b + ".withBackgroundLocation(Lnet/minecraft/resources/ResourceLocation;)" + bd, "dev/keystone/compat/neoforge/Patched.withBackgroundLocation");
        VIRTUALS.put("net/minecraft/core/component/DataComponentMap$Builder.set(Ljava/util/function/Supplier;Ljava/lang/Object;)Lnet/minecraft/core/component/DataComponentMap$Builder;", "dev/keystone/compat/neoforge/Patched.builderSet");
        VIRTUALS.put("net/minecraft/core/component/DataComponentHolder.get(Ljava/util/function/Supplier;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.holderGet");
        VIRTUALS.put("net/minecraft/core/component/DataComponentHolder.getOrDefault(Ljava/util/function/Supplier;Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.holderGetOrDefault");
        VIRTUALS.put("net/minecraft/core/component/DataComponentHolder.has(Ljava/util/function/Supplier;)Z", "dev/keystone/compat/neoforge/Patched.holderHas");
        // 26.x shape (with TooltipDisplay); ItemStack has the DataComponentType one in vanilla
        { String tt = "Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V";
          VIRTUALS.put("net/minecraft/core/component/DataComponentHolder.addToTooltip(Lnet/minecraft/core/component/DataComponentType;" + tt, "dev/keystone/compat/neoforge/Patched.holderAddToTooltip");
          VIRTUALS.put("net/minecraft/core/component/DataComponentHolder.addToTooltip(Ljava/util/function/Supplier;" + tt, "dev/keystone/compat/neoforge/Patched.holderAddToTooltip");
          VIRTUALS.put("net/minecraft/world/item/ItemStack.addToTooltip(Ljava/util/function/Supplier;" + tt, "dev/keystone/compat/neoforge/Patched.holderAddToTooltip@net/minecraft/core/component/DataComponentHolder"); }
        VIRTUALS.put("net/minecraft/world/level/block/state/BlockState.canSustainPlant(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/util/TriState;", "dev/keystone/compat/neoforge/Patched.canSustainPlant26");
        VIRTUALS.put("net/minecraft/core/component/DataComponentHolder.addToTooltip(Ljava/util/function/Supplier;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V", "dev/keystone/compat/neoforge/Patched.holderAddToTooltip");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.addToTooltip(Ljava/util/function/Supplier;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V", "dev/keystone/compat/neoforge/Patched.holderAddToTooltip@net/minecraft/core/component/DataComponentHolder");
        VIRTUALS.put("net/minecraft/world/level/block/entity/BlockEntity$DataComponentInput.get(Ljava/util/function/Supplier;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.inputGet@java/lang/Object");
        VIRTUALS.put("net/minecraft/client/Minecraft.getItemColors()Lnet/minecraft/client/color/item/ItemColors;", "dev/keystone/compat/neoforge/ClientPatched.itemColors");
        // NeoForge (I)DataComponentHolderExtension: component access by registry Supplier (DeferredHolder)
        VIRTUALS.put("net/minecraft/world/item/ItemStack.get(Ljava/util/function/Supplier;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.dcGet");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.getOrDefault(Ljava/util/function/Supplier;Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.dcGetOrDefault");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.has(Ljava/util/function/Supplier;)Z", "dev/keystone/compat/neoforge/Patched.dcHas");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.set(Ljava/util/function/Supplier;Ljava/lang/Object;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.dcSet");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.remove(Ljava/util/function/Supplier;)Ljava/lang/Object;", "dev/keystone/compat/neoforge/Patched.dcRemove");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.getCraftingRemainingItem()Lnet/minecraft/world/item/ItemStack;", "dev/keystone/compat/neoforge/Patched.getCraftingRemainingItem");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.hasCraftingRemainingItem()Z", "dev/keystone/compat/neoforge/Patched.hasCraftingRemainingItem");
        VIRTUALS.put("net/minecraft/world/food/FoodProperties$Builder.effect(Ljava/util/function/Supplier;F)Lnet/minecraft/world/food/FoodProperties$Builder;", "dev/keystone/compat/neoforge/Patched.foodEffect");
        VIRTUALS.put("net/minecraft/world/item/Item.getFoodProperties(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/food/FoodProperties;", "dev/keystone/compat/neoforge/Patched.getFoodProperties");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.getFoodProperties(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/food/FoodProperties;", "dev/keystone/compat/neoforge/Patched.getFoodProperties");
        VIRTUALS.put("net/minecraft/world/effect/MobEffectInstance.getCures()Ljava/util/Set;", "dev/keystone/compat/neoforge/Patched.getCures");
        VIRTUALS.put("net/minecraft/server/level/ServerLevel.isAreaLoaded(Lnet/minecraft/core/BlockPos;I)Z", "dev/keystone/compat/neoforge/Patched.isAreaLoaded");
        // HolderLookup.Provider extensions (interface calls), on the interface and the usual receivers
        for (String o : new String[] {"net/minecraft/core/HolderLookup$Provider", "net/minecraft/core/RegistryAccess", "net/minecraft/core/RegistryAccess$Frozen", "net/minecraft/core/RegistryAccess$ImmutableRegistryAccess"}) {
            VIRTUALS.put(o + ".holder(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;", "dev/keystone/compat/neoforge/Patched.holder@net/minecraft/core/HolderLookup$Provider");
            VIRTUALS.put(o + ".holderOrThrow(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Holder$Reference;", "dev/keystone/compat/neoforge/Patched.holderOrThrow@net/minecraft/core/HolderLookup$Provider");
        }
        VIRTUALS.put("net/minecraft/world/item/ItemStack.canPerformAction(Lnet/neoforged/neoforge/common/ItemAbility;)Z", "dev/keystone/compat/neoforge/Patched.canPerformAction");
        VIRTUALS.put("net/minecraft/world/level/block/state/BlockBehaviour$Properties.lootFrom(Ljava/util/function/Supplier;)Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;", "dev/keystone/compat/neoforge/Patched.lootFrom");
        // ---- 26.x only (Patched26): members NeoForge 26.x patches into vanilla classes that need no mixin ----
        String p26 = "dev/keystone/compat/neoforge/Patched26.";
        STATICS.put("net/minecraft/world/item/DyeColor.getColor(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/DyeColor;", p26 + "dyeColorOf");
        STATICS.put("net/minecraft/world/item/BoneMealItem.applyBonemeal(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Z", p26 + "applyBonemeal");
        for (String o : new String[] {"net/minecraft/core/Holder", "net/minecraft/core/Holder$Direct"}) {
            VIRTUALS.put(o + ".getKey()Lnet/minecraft/resources/ResourceKey;", p26 + "holderKey@net/minecraft/core/Holder");
            VIRTUALS.put(o + ".key()Lnet/minecraft/resources/ResourceKey;", p26 + "holderKey@net/minecraft/core/Holder");
            VIRTUALS.put(o + ".keyOrNull()Lnet/minecraft/resources/ResourceKey;", p26 + "holderKey@net/minecraft/core/Holder");
            VIRTUALS.put(o + ".getDelegate()Lnet/minecraft/core/Holder;", p26 + "holderDelegate@net/minecraft/core/Holder");
        }
        for (String m : new String[] {"getKey", "keyOrNull"}) // Holder$Reference has vanilla key(), not NeoForge's getKey/keyOrNull
            VIRTUALS.put("net/minecraft/core/Holder$Reference." + m + "()Lnet/minecraft/resources/ResourceKey;", p26 + "holderKey@net/minecraft/core/Holder");
        VIRTUALS.put("net/minecraft/core/Holder$Reference.getDelegate()Lnet/minecraft/core/Holder;", p26 + "holderDelegate@net/minecraft/core/Holder");
        VIRTUALS.put("net/minecraft/network/protocol/PacketFlow.isClientbound()Z", p26 + "isClientbound");
        VIRTUALS.put("net/minecraft/network/protocol/PacketFlow.isServerbound()Z", p26 + "isServerbound");
        VIRTUALS.put("net/minecraft/tags/TagKey.getName()Lnet/minecraft/network/chat/Component;", p26 + "tagName");
        VIRTUALS.put("net/minecraft/client/gui/screens/Screen.getMinecraft()Lnet/minecraft/client/Minecraft;", "dev/keystone/compat/neoforge/ClientPatched.screenMinecraft");

        VIRTUALS.put("net/minecraft/world/item/Item$TooltipContext.level()Lnet/minecraft/world/level/Level;", p26 + "tooltipLevel");
        for (String o : new String[] {"net/minecraft/world/level/storage/ValueOutput", "net/minecraft/world/level/storage/TagValueOutput"})
            VIRTUALS.put(o + ".store(Lnet/minecraft/nbt/CompoundTag;)V", p26 + "valueOutputStore@net/minecraft/world/level/storage/ValueOutput");
        VIRTUALS.put("net/minecraft/world/level/storage/loot/LootContext.getQueriedLootTableId()Lnet/minecraft/resources/Identifier;", p26 + "queriedLootTableId");
        VIRTUALS.put("net/minecraft/world/level/storage/loot/LootPool$Builder.name(Ljava/lang/String;)Lnet/minecraft/world/level/storage/loot/LootPool$Builder;", p26 + "lootPoolName");
        VIRTUALS.put("net/minecraft/world/item/ItemStack.update(Ljava/util/function/Supplier;Ljava/lang/Object;Ljava/util/function/UnaryOperator;)Ljava/lang/Object;", p26 + "itemUpdate");
        // NeoForge custom ingredients on 26.x: Ingredient.getCustomIngredient() is added by IngredientExtMixin (no rewrite)
    }

    /** Constructors NeoForge adds to vanilla classes: {@code new X(..)} becomes a static factory call. */
    private static final Map<String, String> CTORS = new HashMap<>();
    static {
        String km = "net/minecraft/client/KeyMapping", ctx = "Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;", mod = "Lnet/neoforged/neoforge/client/settings/KeyModifier;";
        String type = "Lcom/mojang/blaze3d/platform/InputConstants$Type;I", key = "Lcom/mojang/blaze3d/platform/InputConstants$Key;";
        for (String args : new String[] {ctx + type, ctx + key, ctx + mod + type, ctx + mod + key}) {
            CTORS.put(km + ".(Ljava/lang/String;" + args + "Ljava/lang/String;)V", "dev/keystone/compat/neoforge/ClientPatched.keyMapping");
            // 26.x: the last argument is KeyMapping.Category, not a category string
            CTORS.put(km + ".(Ljava/lang/String;" + args + "Lnet/minecraft/client/KeyMapping$Category;)V", "dev/keystone/compat/neoforge/ClientPatched.keyMapping");
        }
        // NeoForge 26.x: new Ingredient(ICustomIngredient) (what ICustomIngredient.toVanilla() does)
        CTORS.put("net/minecraft/world/item/crafting/Ingredient.(Lnet/neoforged/neoforge/common/crafting/ICustomIngredient;)V", "dev/keystone/compat/neoforge/Patched26.customIngredient");
        // NeoForge 26.x keeps the varargs BlockEntityType constructor (vanilla takes a Set)
        CTORS.put("net/minecraft/world/level/saveddata/SavedDataType.(Lnet/minecraft/resources/Identifier;Ljava/util/function/Supplier;Lcom/mojang/serialization/Codec;)V", "dev/keystone/compat/neoforge/Patched.savedDataType");
        CTORS.put("net/minecraft/world/level/block/entity/BlockEntityType.(Lnet/minecraft/world/level/block/entity/BlockEntityType$BlockEntitySupplier;[Lnet/minecraft/world/level/block/Block;)V", "dev/keystone/compat/neoforge/Patched.blockEntityType");
        // 26.x: NeoForge's FluidModel.Unbaked last argument is FluidTintSource (a BlockTintSource)
        String mat = "Lnet/minecraft/client/resources/model/sprite/Material;";
        CTORS.put("net/minecraft/client/renderer/block/FluidModel$Unbaked.(" + mat + mat + mat + "Lnet/neoforged/neoforge/client/fluid/FluidTintSource;)V",
                "dev/keystone/compat/neoforge/ClientPatched.fluidModelUnbaked");
    }
    /**
     * NeoForge constructors that also work as super() calls: a static adapter consumes the trailing NeoForge-only
     * arguments and leaves one value; with "swap" it is swapped below the remaining argument. Value: adapter|vanillaDesc|swap.
     */
    private static final Map<String, String[]> SHAPED_CTORS = new HashMap<>();
    static {
        SHAPED_CTORS.put("net/minecraft/world/level/block/FenceGateBlock.(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundEvent;)V",
            new String[] {"dev/keystone/compat/neoforge/Patched.fenceGateSounds(Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundEvent;)Lnet/minecraft/world/level/block/state/properties/WoodType;",
                "(Lnet/minecraft/world/level/block/state/properties/WoodType;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V", "swap"});
    }
    // 26.x mods use the 26.x names of the same vanilla types (the shims are translated the same way at build time):
    // every key is also registered under those names. On 1.21.1/1.20.1 the extra keys never match.
    static {
        for (Map<String, ?> map : java.util.Arrays.<Map<String, ?>>asList(FIELDS, STATICS, VIRTUALS, CTORS, SHAPED_CTORS)) {
            @SuppressWarnings("unchecked") Map<String, Object> m = (Map<String, Object>) map;
            for (Map.Entry<String, Object> e : new java.util.ArrayList<>(m.entrySet())) {
                String k = to26x(e.getKey());
                if (!k.equals(e.getKey())) m.putIfAbsent(k, e.getValue() instanceof String[] ? to26x((String[]) e.getValue()) : e.getValue());
            }
        }
    }
    private static String to26x(String s) {
        return s.replace("Lnet/minecraft/resources/ResourceLocation;", "Lnet/minecraft/resources/Identifier;")
                .replace("net/minecraft/client/gui/GuiGraphics.", "net/minecraft/client/gui/GuiGraphicsExtractor.")
                .replace("Lnet/minecraft/client/gui/GuiGraphics;", "Lnet/minecraft/client/gui/GuiGraphicsExtractor;");
    }
    private static String[] to26x(String[] v) { String[] r = new String[v.length]; for (int i = 0; i < v.length; i++) r[i] = to26x(v[i]); return r; }
    private PatchedMembers() {}
    /** Targets that only the 26.x adapter has; the 1.x adapters leave such calls alone. */
    private static boolean only26x(String to) { return to.startsWith("dev/keystone/compat/neoforge/FluidTypes.") || to.startsWith("dev/keystone/compat/neoforge/Patched26.") || to.equals(NULL_RESULT); }
    private static boolean isLegacyGame() { String v = dev.keystone.loader.KeystoneLoader.gameVersion(); return v != null && v.startsWith("1."); }

    static void apply(ClassNode node) {
        for (MethodNode m : node.methods) ctors(m);
        for (MethodNode m : node.methods)
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode && i.getOpcode() == org.objectweb.asm.Opcodes.INVOKESTATIC) {
                    MethodInsnNode mi = (MethodInsnNode) i;
                    String to = STATICS.get(mi.owner + "." + mi.name + mi.desc);
                    if (to != null && only26x(to) && isLegacyGame()) to = null;
                    if (to != null) { int dot = to.indexOf('.'); mi.owner = to.substring(0, dot); mi.name = to.substring(dot + 1); mi.itf = false; }
                    continue;
                }
                if (i instanceof MethodInsnNode && (i.getOpcode() == org.objectweb.asm.Opcodes.INVOKEVIRTUAL || i.getOpcode() == org.objectweb.asm.Opcodes.INVOKEINTERFACE
                        || (i.getOpcode() == org.objectweb.asm.Opcodes.INVOKESPECIAL && !((MethodInsnNode) i).name.equals("<init>")))) { // super.x() to a NeoForge-added method: same static body
                    MethodInsnNode mi = (MethodInsnNode) i;
                    String to = VIRTUALS.get(mi.owner + "." + mi.name + mi.desc);
                    if (to != null && only26x(to) && isLegacyGame()) to = null; // the 1.x adapters have no FluidTypes / Patched26
                    if (to != null && to.equals(NULL_RESULT)) {
                        m.instructions.insertBefore(mi, new InsnNode(org.objectweb.asm.Opcodes.POP));
                        m.instructions.set(mi, new InsnNode(org.objectweb.asm.Opcodes.ACONST_NULL));
                        continue;
                    }
                    if (to != null) {
                        String recv = mi.owner;
                        int at = to.indexOf('@');
                        if (at > 0) { recv = to.substring(at + 1); to = to.substring(0, at); }
                        int dot = to.indexOf('.');
                        mi.desc = mi.name.equals("hasChannel") ? "(L" + mi.owner + ";Ljava/lang/Object;)Z" : mi.name.equals("getPersistentData") ? "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/nbt/CompoundTag;" : "(L" + recv + ";" + mi.desc.substring(1);
                        mi.owner = to.substring(0, dot); mi.name = to.substring(dot + 1);
                        mi.setOpcode(org.objectweb.asm.Opcodes.INVOKESTATIC); mi.itf = false;
                    }
                    continue;
                }
                if (!(i instanceof FieldInsnNode)) continue;
                FieldInsnNode f = (FieldInsnNode) i;
                String to = FIELDS.get(f.owner + "." + f.name);
                if (to == null) continue;
                int dot = to.indexOf('.');
                f.owner = to.substring(0, dot); f.name = to.substring(dot + 1);
            }
    }

    private static void ctors(MethodNode m) {
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i.getOpcode() != org.objectweb.asm.Opcodes.INVOKESPECIAL || !((MethodInsnNode) i).name.equals("<init>")) continue;
            MethodInsnNode mi = (MethodInsnNode) i;
            String[] sh = SHAPED_CTORS.get(mi.owner + "." + mi.desc);
            if (sh == null) continue;
            int dot = sh[0].indexOf('.'), par = sh[0].indexOf('(');
            m.instructions.insertBefore(mi, new MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, sh[0].substring(0, dot), sh[0].substring(dot + 1, par), sh[0].substring(par), false));
            if ("swap".equals(sh[2])) m.instructions.insertBefore(mi, new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.SWAP));
            mi.desc = sh[1];
        }
        java.util.ArrayDeque<TypeInsnNode> news = new java.util.ArrayDeque<>();
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i.getOpcode() == org.objectweb.asm.Opcodes.NEW) { news.push((TypeInsnNode) i); continue; }
            if (i.getOpcode() != org.objectweb.asm.Opcodes.INVOKESPECIAL || !((MethodInsnNode) i).name.equals("<init>")) continue;
            MethodInsnNode mi = (MethodInsnNode) i;
            TypeInsnNode n = news.isEmpty() || !news.peek().desc.equals(mi.owner) ? null : news.pop();
            String to = CTORS.get(mi.owner + "." + mi.desc);
            if (to == null || n == null || n.getNext() == null || n.getNext().getOpcode() != org.objectweb.asm.Opcodes.DUP) continue;
            AbstractInsnNode after = n.getNext().getNext();
            // javac shape "new; dup; astore x; <args>; invokespecial": the object lives only in local x
            if (after != null && after.getOpcode() == org.objectweb.asm.Opcodes.ASTORE) {
                int var = ((VarInsnNode) after).var;
                m.instructions.remove(after); m.instructions.remove(n.getNext()); m.instructions.remove(n);
                int dot = to.indexOf('.');
                MethodInsnNode call = new MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, to.substring(0, dot), to.substring(dot + 1),
                    (mi.desc.substring(0, mi.desc.length() - 1) + "L" + mi.owner + ";").replace("Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;", "Ljava/lang/Object;")
                        .replace("Lnet/neoforged/neoforge/client/settings/KeyModifier;", "Ljava/lang/Object;"), false);
                m.instructions.insert(mi, new VarInsnNode(org.objectweb.asm.Opcodes.ASTORE, var));
                m.instructions.set(mi, call);
                continue;
            }
            // only plain javac shape: an optimiser that stores or duplicates the new object further would be left broken
            if (after == null || after.getOpcode() == org.objectweb.asm.Opcodes.ASTORE || after.getOpcode() >= org.objectweb.asm.Opcodes.DUP && after.getOpcode() <= org.objectweb.asm.Opcodes.SWAP) continue;
            m.instructions.remove(n.getNext()); m.instructions.remove(n);
            int dot = to.indexOf('.');
            m.instructions.set(mi, new MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, to.substring(0, dot), to.substring(dot + 1),
                (mi.desc.substring(0, mi.desc.length() - 1) + "L" + mi.owner + ";").replace("Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;", "Ljava/lang/Object;")
                    .replace("Lnet/neoforged/neoforge/client/settings/KeyModifier;", "Ljava/lang/Object;"), false));
        }
    }
}
