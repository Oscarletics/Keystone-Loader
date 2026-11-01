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
        STATICS.put("net/minecraft/world/item/CreativeModeTab.builder()Lnet/minecraft/world/item/CreativeModeTab$Builder;", "dev/keystone/compat/neoforge/Patched.creativeTabBuilder");
    }
    /** Instance methods NeoForge adds; redirected to statics taking the receiver first. */
    private static final Map<String, String> VIRTUALS = new HashMap<>();
    static {
        String b = "net/minecraft/world/item/CreativeModeTab$Builder", bd = "L" + b + ";";
        for (String n : new String[] {"withTabsBefore", "withTabsAfter"}) {
            VIRTUALS.put(b + "." + n + "([Lnet/minecraft/resources/ResourceKey;)" + bd, "dev/keystone/compat/neoforge/Patched." + n);
            VIRTUALS.put(b + "." + n + "([Lnet/minecraft/resources/ResourceLocation;)" + bd, "dev/keystone/compat/neoforge/Patched." + n);
        }
        VIRTUALS.put(b + ".withSearchBar()" + bd, "dev/keystone/compat/neoforge/Patched.withSearchBar");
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
    }
    /** Constructors NeoForge adds to vanilla classes: {@code new X(..)} becomes a static factory call. */
    private static final Map<String, String> CTORS = new HashMap<>();
    static {
        String km = "net/minecraft/client/KeyMapping", ctx = "Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;", mod = "Lnet/neoforged/neoforge/client/settings/KeyModifier;";
        String type = "Lcom/mojang/blaze3d/platform/InputConstants$Type;I", key = "Lcom/mojang/blaze3d/platform/InputConstants$Key;";
        for (String args : new String[] {ctx + type, ctx + key, ctx + mod + type, ctx + mod + key})
            CTORS.put(km + ".(Ljava/lang/String;" + args + "Ljava/lang/String;)V", "dev/keystone/compat/neoforge/ClientPatched.keyMapping");
    }
    private PatchedMembers() {}

    static void apply(ClassNode node) {
        for (MethodNode m : node.methods) ctors(m);
        for (MethodNode m : node.methods)
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode && i.getOpcode() == org.objectweb.asm.Opcodes.INVOKESTATIC) {
                    MethodInsnNode mi = (MethodInsnNode) i;
                    String to = STATICS.get(mi.owner + "." + mi.name + mi.desc);
                    if (to != null) { int dot = to.indexOf('.'); mi.owner = to.substring(0, dot); mi.name = to.substring(dot + 1); mi.itf = false; }
                    continue;
                }
                if (i instanceof MethodInsnNode && i.getOpcode() == org.objectweb.asm.Opcodes.INVOKEVIRTUAL) {
                    MethodInsnNode mi = (MethodInsnNode) i;
                    String to = VIRTUALS.get(mi.owner + "." + mi.name + mi.desc);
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
        java.util.ArrayDeque<TypeInsnNode> news = new java.util.ArrayDeque<>();
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i.getOpcode() == org.objectweb.asm.Opcodes.NEW) { news.push((TypeInsnNode) i); continue; }
            if (i.getOpcode() != org.objectweb.asm.Opcodes.INVOKESPECIAL || !((MethodInsnNode) i).name.equals("<init>")) continue;
            MethodInsnNode mi = (MethodInsnNode) i;
            TypeInsnNode n = news.isEmpty() || !news.peek().desc.equals(mi.owner) ? null : news.pop();
            String to = CTORS.get(mi.owner + "." + mi.desc);
            if (to == null || n == null || n.getNext() == null || n.getNext().getOpcode() != org.objectweb.asm.Opcodes.DUP) continue;
            AbstractInsnNode after = n.getNext().getNext();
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
