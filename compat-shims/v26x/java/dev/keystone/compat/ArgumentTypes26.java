package dev.keystone.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import java.lang.reflect.Proxy;
import java.util.function.Predicate;

/**
 * 26.4's command tree only accepts {@code SerializableArgument}'s Brigadier wrapper.
 * Mods compiled against 26.3 pass the argument object itself. Wrapping is reflective so this class
 * still loads on 26.3, where {@code SerializableArgument} does not exist and {@link #wrap} is never called.
 */
public final class ArgumentTypes26 {
    private ArgumentTypes26() {}

    public static ArgumentType<?> wrap(ArgumentType<?> type) {
        if (type == null) return null;
        try {
            Class<?> serializable = Class.forName("net.minecraft.commands.arguments.SerializableArgument");
            if (serializable.isInstance(type)) {
                Class<?> wrapper = Class.forName(
                        "net.minecraft.commands.arguments.SerializableArgument$BrigadierWrapper");
                if (wrapper.isInstance(type)) return type;
                return (ArgumentType<?>) serializable.getMethod("toBrigadier").invoke(type);
            }
        } catch (ClassNotFoundException e) {
            // 26.3 has no SerializableArgument, and wrap is not called there.
            return type;
        } catch (ReflectiveOperationException e) {
            return type;
        }
        // Brigadier's own argument types are not SerializableArgument. 26.4's tree rejects them.
        if (type instanceof StringArgumentType string) return stringArgument(string);
        if (type instanceof IntegerArgumentType integer) return integerArgument(integer);
        return type;
    }

    private static ArgumentType<?> stringArgument(StringArgumentType type) {
        String method = switch (type.getType()) {
            case SINGLE_WORD -> "word";
            case GREEDY_PHRASE -> "greedyString";
            case QUOTABLE_PHRASE -> "string";
        };
        return invoke("net.minecraft.commands.arguments.StringArgument", method, type);
    }

    private static ArgumentType<?> integerArgument(IntegerArgumentType type) {
        try {
            Class<?> c = Class.forName("net.minecraft.commands.arguments.IntegerArgument");
            int min = type.getMinimum();
            int max = type.getMaximum();
            if (min == Integer.MIN_VALUE && max == Integer.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("integer").invoke(null);
            }
            if (max == Integer.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("integer", int.class).invoke(null, min);
            }
            return (ArgumentType<?>) c.getMethod("integer", int.class, int.class).invoke(null, min, max);
        } catch (ReflectiveOperationException e) {
            return type;
        }
    }

    private static ArgumentType<?> invoke(String owner, String method, ArgumentType<?> fallback) {
        try {
            return (ArgumentType<?>) Class.forName(owner).getMethod(method).invoke(null);
        } catch (ReflectiveOperationException e) {
            return fallback;
        }
    }

    /**
     * 26.4's suggestion snapshot only accepts {@code CustomSuggestion.BrigadierWrapper}.
     * A legacy provider is wrapped so the tree can be built. Tab-complete still calls
     * {@code getSuggestions}; the serialized form is a unit type, so a remote client
     * does not receive the mod's suggestion list.
     */
    public static SuggestionProvider<?> wrapSuggestion(SuggestionProvider<?> provider) {
        if (provider == null) return null;
        try {
            Class<?> custom = Class.forName("net.minecraft.commands.suggestions.CustomSuggestion");
            Class<?> wrapper = Class.forName("net.minecraft.commands.suggestions.CustomSuggestion$BrigadierWrapper");
            if (wrapper.isInstance(provider)) return provider;
            Class<?> serial = Class.forName("net.minecraft.commands.suggestions.SerializableCustomSuggestion");
            Object[] typeHolder = new Object[1];
            Object suggestion = Proxy.newProxyInstance(serial.getClassLoader(), new Class<?>[] { serial },
                    (proxy, method, args) -> {
                        if (method.getDeclaringClass() == Object.class) {
                            return switch (method.getName()) {
                                case "toString" -> "legacy-suggestion:" + provider.getClass().getName();
                                case "hashCode" -> System.identityHashCode(proxy);
                                case "equals" -> proxy == (args == null ? null : args[0]);
                                default -> null;
                            };
                        }
                        return switch (method.getName()) {
                            case "generate" -> suggest(provider, args[0], (SuggestionsBuilder) args[1]);
                            case "serializable" -> proxy;
                            case "type" -> typeHolder[0];
                            default -> null;
                        };
                    });
            typeHolder[0] = serial.getMethod("singletonType", serial).invoke(null, suggestion);
            return (SuggestionProvider<?>) wrapper.getConstructor(custom).newInstance(suggestion);
        } catch (ClassNotFoundException e) {
            return provider;
        } catch (ReflectiveOperationException e) {
            return provider;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object suggest(SuggestionProvider<?> provider, Object context, SuggestionsBuilder builder)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return provider.getSuggestions((CommandContext) context, builder);
    }

    /**
     * 26.4 keeps only {@code PermissionProviderCheck} (or the brigadier default) on a node.
     * A mod predicate that needs the full command source cannot be replayed from a
     * {@code PermissionSet}, so the node is left open. Command bodies still see the source.
     */
    public static Predicate<?> wrapRequirement(Predicate<?> requirement) {
        if (requirement == null) return null;
        try {
            Class<?> check = Class.forName("net.minecraft.server.permissions.PermissionProviderCheck");
            if (check.isInstance(requirement)) return requirement;
            return (Predicate<?>) check.getField("ALWAYS_PASS").get(null);
        } catch (ClassNotFoundException e) {
            return requirement;
        } catch (ReflectiveOperationException e) {
            return requirement;
        }
    }
}
