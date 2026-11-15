package dev.keystone.compat.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
/** Respawn / return from the End: copies NeoForge attachments (all when alive, else only copyOnDeath ones). */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerAttachCopyMixin {
    @Inject(method = "restoreFrom", at = @At("RETURN"))
    private void keystone$copyAttachments(ServerPlayer old, boolean alive, CallbackInfo ci) {
        Object self = this;
        dev.keystone.compat.neoforge.Attachments.copy((net.neoforged.neoforge.attachment.IAttachmentHolder) old,
            ((dev.keystone.compat.neoforge.AttachmentHolderAccess) old).keystone$attachmentsOrNull(),
            ((dev.keystone.compat.neoforge.AttachmentHolderAccess) self).keystone$attachments(), old.registryAccess(), alive);
    }
}
