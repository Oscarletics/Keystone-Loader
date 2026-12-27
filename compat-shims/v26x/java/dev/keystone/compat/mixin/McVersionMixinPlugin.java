package dev.keystone.compat.mixin;

import dev.keystone.loader.KeystoneLoader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Skips compatibility mixins whose targets are missing on the running 26.x release.
 * The adapter is always compiled against 26.3, and these configs load for native clients too,
 * so a missing target would crash a client that has no converted mods.
 *
 * Server mixins apply on every supported 26.x version. Client mixins apply except where the
 * method or class they need does not exist (checked against the 26.1, 26.2, 26.3 and 26.4 jars).
 */
public final class McVersionMixinPlugin implements IMixinConfigPlugin {
    /** {@code Hud} and {@code Gui.setScreen} arrived in 26.2. 26.1 keeps the screen on {@code Minecraft}. */
    private static final Set<String> BEFORE_26_2 = Set.of(
            "HudMixin",
            "ScreenLifecycleMixin",
            "FabricGuiScreenMixin"
    );

    /**
     * The {@code setTooltipForNextFrame(Font, List, Optional, int, int, Identifier, boolean)} overload
     * this mixin injects into exists on 26.3 only. One required inject failing fails the whole mixin.
     */
    private static final Set<String> ONLY_26_3 = Set.of("GuiGraphicsExtractorTooltipMixin");

    /**
     * 26.4 replaced {@code ID_MAPPER} with {@code bootstrap(WritableRegistry)}, removed
     * {@code ClientSuggestionProvider} and {@code ClientPacketListener.handleCommands}, dropped
     * {@code Hud.extractTabList} and {@code AbstractContainerScreen.hoveredSlot}, and replaced
     * {@code Commands.dispatcher} with {@code SuggestionBox} / {@code ParseBox}. Command registration
     * on 26.4 goes through {@code CommandsRegistrationMixin} instead.
     */
    private static final Set<String> FROM_26_4 = Set.of(
            "FabricClientCommandsMixin",
            "FabricClientCommandSourceMixin",
            "SpecialModelRenderersMixin",
            "SpriteSourcesMixin",
            "ItemModelsMixin",
            "AbstractContainerScreenAccessMixin",
            "HudMixin",
            "ConditionalItemModelPropertiesMixin",
            "SelectItemModelPropertiesMixin",
            "ItemTintSourcesMixin",
            "RangeSelectItemModelPropertiesMixin",
            "CommandsMixin"
    );

    public static boolean atLeast(int major, int minor, int patch) {
        String v = KeystoneLoader.gameVersion();
        if (v == null || v.isEmpty()) return true; // compile-time / unset: keep 26.3 behaviour
        String[] bits = v.split("\\.");
        int maj = bits.length > 0 ? parse(bits[0]) : 0;
        int min = bits.length > 1 ? parse(bits[1]) : 0;
        int pat = bits.length > 2 ? parse(bits[2]) : 0;
        if (maj != major) return maj > major;
        if (min != minor) return min > minor;
        return pat >= patch;
    }

    private static int parse(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        // Ingredient.getSingleItem() exists from 26.3 (including 26.4). require=0 is the belt-and-braces.
        if (mixinClassName.endsWith(".IngredientExtSingleMixin")) return atLeast(26, 3, 0);
        // 26.4 changed dimension()'s return type. Unset version stays on the 26.3 method, so this bridge stays off.
        if (mixinClassName.endsWith(".DimensionArgumentCompatMixin")
                || mixinClassName.endsWith(".EntityArgumentCompatMixin")
                || mixinClassName.endsWith(".ArgumentBuilderCompatMixin")
                || mixinClassName.endsWith(".RequiredArgumentBuilderCompatMixin")) {
            String v = KeystoneLoader.gameVersion();
            return v != null && !v.isEmpty() && atLeast(26, 4, 0);
        }
        // Unset version: keep 26.3 behaviour (atLeast treats unset as "new enough", which would also trip the 26.4 skips).
        if (KeystoneLoader.gameVersion() == null || KeystoneLoader.gameVersion().isEmpty()) return true;
        if (!atLeast(26, 2, 0) && BEFORE_26_2.contains(simple)) return false;
        if (!is26_3() && ONLY_26_3.contains(simple)) return false;
        if (atLeast(26, 4, 0) && FROM_26_4.contains(simple)) return false;
        return true;
    }

    /**
     * 26.4 stores only {@code SerializableArgument.BrigadierWrapper} in the command tree.
     * Mods built before that pass the argument object itself into {@code Commands.argument}.
     */
    private static void wrapLegacyArguments(ClassNode target) {
        String v = KeystoneLoader.gameVersion();
        if (v == null || v.isEmpty() || !atLeast(26, 4, 0)) return;
        String desc = "(Ljava/lang/String;Lcom/mojang/brigadier/arguments/ArgumentType;)Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;";
        for (MethodNode mn : target.methods) {
            if (!"argument".equals(mn.name) || !desc.equals(mn.desc)) continue;
            InsnList in = new InsnList();
            in.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            in.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/keystone/compat/ArgumentTypes26", "wrap",
                    "(Lcom/mojang/brigadier/arguments/ArgumentType;)Lcom/mojang/brigadier/arguments/ArgumentType;", false));
            in.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ASTORE, 1));
            in.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            in.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            in.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "com/mojang/brigadier/builder/RequiredArgumentBuilder", "argument",
                    "(Ljava/lang/String;Lcom/mojang/brigadier/arguments/ArgumentType;)Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;", false));
            in.add(new InsnNode(Opcodes.ARETURN));
            mn.instructions = in;
            mn.tryCatchBlocks = null;
            mn.maxStack = 2;
            mn.maxLocals = 2;
            return;
        }
    }

    private static void addBridge(ClassNode target, String name, String desc, java.util.function.Consumer<MethodNode> body) {
        for (MethodNode existing : target.methods) {
            if (name.equals(existing.name) && desc.equals(existing.desc)) return;
        }
        MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, name, desc, null, null);
        body.accept(bridge);
        bridge.maxLocals = 0;
        target.methods.add(bridge);
    }

    /** True for 26.3 and 26.3.x. An unset version counts as 26.3, matching {@link #atLeast}. */
    private static boolean is26_3() {
        String v = KeystoneLoader.gameVersion();
        if (v == null || v.isEmpty()) return true;
        return v.equals("26.3") || v.startsWith("26.3.");
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".CommandsRegistrationMixin")) {
            wrapLegacyArguments(targetClass);
            return;
        }
        if (!mixinClassName.endsWith(".DimensionArgumentCompatMixin")
                && !mixinClassName.endsWith(".EntityArgumentCompatMixin")) return;
        String iface = "com/mojang/brigadier/arguments/ArgumentType";
        if (!targetClass.interfaces.contains(iface)) targetClass.interfaces.add(iface);
        if (mixinClassName.endsWith(".DimensionArgumentCompatMixin")) {
            // Chunky (and other mods built before 26.4) invokes dimension()LDimensionArgument;.
            // 26.4's method returns ArgumentType instead, which is a different JVM method.
            addBridge(targetClass, "dimension", "()Lnet/minecraft/commands/arguments/DimensionArgument;", bridge -> {
                bridge.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC,
                        "net/minecraft/commands/arguments/DimensionArgument", "INSTANCE",
                        "Lnet/minecraft/commands/arguments/DimensionArgument;"));
                bridge.instructions.add(new InsnNode(Opcodes.ARETURN));
                bridge.maxStack = 1;
            });
        } else if (mixinClassName.endsWith(".EntityArgumentCompatMixin")) {
            addBridge(targetClass, "player", "()Lnet/minecraft/commands/arguments/EntityArgument;", bridge -> {
                bridge.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW,
                        "net/minecraft/commands/arguments/EntityArgument"));
                bridge.instructions.add(new InsnNode(Opcodes.DUP));
                bridge.instructions.add(new InsnNode(Opcodes.ICONST_1));
                bridge.instructions.add(new InsnNode(Opcodes.ICONST_1));
                bridge.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESPECIAL,
                        "net/minecraft/commands/arguments/EntityArgument", "<init>", "(ZZ)V", false));
                bridge.instructions.add(new InsnNode(Opcodes.ARETURN));
                bridge.maxStack = 3;
            });
        }
    }
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
