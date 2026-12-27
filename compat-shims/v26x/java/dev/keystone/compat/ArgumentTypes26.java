package dev.keystone.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.network.chat.Component;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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
            // Contextful/ContextFree brigadier wrappers implement BrigadierWrapper, not SerializableArgument.
            // Vanilla commands already pass those wrappers; replacing them rejects /setblock and /give.
            Class<?> wrapper = Class.forName(
                    "net.minecraft.commands.arguments.SerializableArgument$BrigadierWrapper");
            if (wrapper.isInstance(type)) return type;
            if (serializable.isInstance(type)) {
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
        if (type instanceof BoolArgumentType) return invoke("net.minecraft.commands.arguments.BooleanArgument", "bool", type);
        if (type instanceof FloatArgumentType f) return floatArgument(f);
        if (type instanceof DoubleArgumentType d) return doubleArgument(d);
        if (type instanceof LongArgumentType l) return longArgument(l);
        return unsupported(type);
    }

    private static final Set<String> UNSUPPORTED_LOGGED = ConcurrentHashMap.newKeySet();

    /**
     * An argument this version cannot parse. The command still registers and the tree packet still
     * builds; using the argument tells the player why. One log line per class, never the whole mod.
     */
    private static ArgumentType<?> unsupported(ArgumentType<?> type) {
        String name = type.getClass().getName();
        if (UNSUPPORTED_LOGGED.add(name)) {
            KeystoneLoader.log("Keystone: command argument " + name
                    + " is not bridged on this Minecraft version. Commands that use it reject that argument instead of failing the mod.");
        }
        try {
            Class<?> serial = Class.forName("net.minecraft.commands.arguments.SerializableArgument");
            Object[] typeHolder = new Object[1];
            SimpleCommandExceptionType error = new SimpleCommandExceptionType(
                    Component.literal("Keystone: argument " + name + " is not available on this Minecraft version"));
            Object arg = Proxy.newProxyInstance(serial.getClassLoader(), new Class<?>[] { serial },
                    (proxy, method, args) -> {
                        if (method.getDeclaringClass() == Object.class) {
                            return switch (method.getName()) {
                                case "toString" -> "unsupported-argument:" + name;
                                case "hashCode" -> System.identityHashCode(proxy);
                                case "equals" -> proxy == (args == null ? null : args[0]);
                                default -> null;
                            };
                        }
                        if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
                        return switch (method.getName()) {
                            case "parse" -> { throw error.create(); }
                            case "type" -> typeHolder[0];
                            case "getExamples" -> List.of();
                            default -> null;
                        };
                    });
            typeHolder[0] = serial.getMethod("singletonType", serial).invoke(null, arg);
            return (ArgumentType<?>) serial.getMethod("toBrigadier").invoke(arg);
        } catch (ReflectiveOperationException e) {
            return type;
        }
    }

    private static ArgumentType<?> floatArgument(FloatArgumentType type) {
        try {
            Class<?> c = Class.forName("net.minecraft.commands.arguments.FloatArgument");
            float min = type.getMinimum();
            float max = type.getMaximum();
            if (min == -Float.MAX_VALUE && max == Float.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("floatArg").invoke(null);
            }
            if (max == Float.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("floatArg", float.class).invoke(null, min);
            }
            return (ArgumentType<?>) c.getMethod("floatArg", float.class, float.class).invoke(null, min, max);
        } catch (ReflectiveOperationException e) {
            return unsupported(type);
        }
    }

    private static ArgumentType<?> doubleArgument(DoubleArgumentType type) {
        try {
            Class<?> c = Class.forName("net.minecraft.commands.arguments.DoubleArgument");
            double min = type.getMinimum();
            double max = type.getMaximum();
            if (min == -Double.MAX_VALUE && max == Double.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("doubleArg").invoke(null);
            }
            if (max == Double.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("doubleArg", double.class).invoke(null, min);
            }
            return (ArgumentType<?>) c.getMethod("doubleArg", double.class, double.class).invoke(null, min, max);
        } catch (ReflectiveOperationException e) {
            return unsupported(type);
        }
    }

    private static ArgumentType<?> longArgument(LongArgumentType type) {
        try {
            Class<?> c = Class.forName("net.minecraft.commands.arguments.LongArgument");
            long min = type.getMinimum();
            long max = type.getMaximum();
            if (min == Long.MIN_VALUE && max == Long.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("longArg").invoke(null);
            }
            if (max == Long.MAX_VALUE) {
                return (ArgumentType<?>) c.getMethod("longArg", long.class).invoke(null, min);
            }
            return (ArgumentType<?>) c.getMethod("longArg", long.class, long.class).invoke(null, min, max);
        } catch (ReflectiveOperationException e) {
            return unsupported(type);
        }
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
     * A legacy provider is wrapped so the tree can be built. The form sent to a remote client
     * is {@code AskServer}: the client asks, and the server runs the original provider.
     * When {@code AskServer} is missing the serialized form stays a unit type and stays quiet.
     */
    public static SuggestionProvider<?> wrapSuggestion(SuggestionProvider<?> provider) {
        if (provider == null) return null;
        try {
            Class<?> custom = Class.forName("net.minecraft.commands.suggestions.CustomSuggestion");
            Class<?> wrapper = Class.forName("net.minecraft.commands.suggestions.CustomSuggestion$BrigadierWrapper");
            if (wrapper.isInstance(provider)) return provider;
            Class<?> serial = Class.forName("net.minecraft.commands.suggestions.SerializableCustomSuggestion");
            Object ask = askServer();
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
                            case "serializable" -> ask != null ? ask : proxy;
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

    /** {@code AskServer.INSTANCE}, or null when this game has no ask-server suggestion. */
    private static Object askServer() {
        try {
            return Class.forName("net.minecraft.commands.suggestions.AskServer").getField("INSTANCE").get(null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /**
     * The suggestion dispatcher calls the provider with a {@code SuggestionContext}. A 26.3 provider
     * reads a {@code CommandSourceStack}, so swap the source when one can be recovered from the
     * context's entity. A provider that only reads the builder still sees the original context.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object suggest(SuggestionProvider<?> provider, Object context, SuggestionsBuilder builder)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandContext<?> ctx = (CommandContext<?>) context;
        Object source = ctx.getSource();
        Class<?> stackClass = commandSourceStack();
        if (stackClass != null && !stackClass.isInstance(source)) {
            Object stack = LegacyRequirement.commandSource(source);
            if (stack != null) {
                try {
                    Object shifted = ctx.getClass().getMethod("copyFor", Object.class).invoke(ctx, stack);
                    if (shifted instanceof CommandContext<?> next) ctx = next;
                } catch (ReflectiveOperationException ignored) {
                    // Keep the suggestion context. Builder-only providers still complete.
                }
            }
        }
        return provider.getSuggestions((CommandContext) ctx, builder);
    }

    private static Class<?> commandSourceStack() {
        try {
            return Class.forName("net.minecraft.commands.CommandSourceStack");
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    /**
     * 26.4 keeps only {@code PermissionProviderCheck} (or the brigadier default) on a node.
     * Anything else is wrapped so the original predicate still runs against the command source.
     * Never substitute an always-pass check: brigadier applies {@code requires} at execution.
     */
    public static Predicate<?> wrapRequirement(Predicate<?> requirement) {
        if (requirement == null || requirement instanceof LegacyRequirement) return requirement;
        try {
            Class<?> check = Class.forName("net.minecraft.server.permissions.PermissionProviderCheck");
            if (check.isInstance(requirement)) return requirement;
        } catch (ClassNotFoundException e) {
            return requirement;
        }
        return new LegacyRequirement(requirement);
    }
}
