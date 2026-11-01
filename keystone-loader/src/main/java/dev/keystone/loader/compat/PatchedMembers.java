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
                        int dot = to.indexOf('.');
                        mi.desc = "(L" + mi.owner + ";" + mi.desc.substring(1);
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
            m.instructions.remove(n.getNext()); m.instructions.remove(n);
            int dot = to.indexOf('.');
            m.instructions.set(mi, new MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, to.substring(0, dot), to.substring(dot + 1),
                (mi.desc.substring(0, mi.desc.length() - 1) + "L" + mi.owner + ";").replace("Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;", "Ljava/lang/Object;")
                    .replace("Lnet/neoforged/neoforge/client/settings/KeyModifier;", "Ljava/lang/Object;"), false));
        }
    }
}
