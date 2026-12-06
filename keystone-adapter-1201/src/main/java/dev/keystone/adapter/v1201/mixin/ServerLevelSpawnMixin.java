package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.Entities1201;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts {@code EntityEvents.SPAWN} for every entity successfully added to a server world. */
@Mixin(ServerLevel.class)
public class ServerLevelSpawnMixin {
    @Inject(method = "addFreshEntity", at = @At("RETURN"))
    private void keystone$spawn(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity != null && Boolean.TRUE.equals(cir.getReturnValue())) {
            Entities1201.postSpawn((ServerLevel) (Object) this, entity);
        }
    }
}
