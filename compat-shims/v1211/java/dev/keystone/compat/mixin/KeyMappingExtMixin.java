package dev.keystone.compat.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge's KeyMapping additions: bound key, conflict context and modifier (held, not rebindable). */
@Mixin(KeyMapping.class)
abstract class KeyMappingExtMixin implements dev.keystone.compat.neoforge.KeyMappingExt {
    @Shadow private InputConstants.Key key;
    private IKeyConflictContext keystone$ctx = KeyConflictContext.UNIVERSAL;
    private KeyModifier keystone$mod = KeyModifier.NONE;

    public InputConstants.Key getKey() { return key; }
    public IKeyConflictContext getKeyConflictContext() { return keystone$ctx; }
    public void setKeyConflictContext(IKeyConflictContext c) { keystone$ctx = c == null ? KeyConflictContext.UNIVERSAL : c; }
    public KeyModifier getKeyModifier() { return keystone$mod; }
    public KeyModifier getDefaultKeyModifier() { return keystone$mod; }
    public void keystone$setModifier(KeyModifier m) { keystone$mod = m == null ? KeyModifier.NONE : m; }
    public boolean isConflictContextAndModifierActive() { return keystone$ctx.isActive() && keystone$mod.isActive(keystone$ctx); }
    public boolean isActiveAndMatches(InputConstants.Key k) { return k != InputConstants.UNKNOWN && k.equals(key) && isConflictContextAndModifierActive(); }
}
