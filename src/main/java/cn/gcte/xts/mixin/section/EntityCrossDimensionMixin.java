package cn.gcte.xts.mixin.section;

import cn.gcte.xts.features.section.SectionRenderManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityCrossDimensionMixin {

    @Inject(
            method = "teleportCrossDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/world/entity/Entity;",
            at = @At("RETURN")
    )
    private void xts$onCrossDimension(ServerLevel from, ServerLevel to,
                                      TeleportTransition transition,
                                      CallbackInfoReturnable<Entity> cir) {
        if (!((Entity) (Object) this instanceof ServerPlayer player)) return;
        Entity result = cir.getReturnValue();
        if (result == null) return;

        to.getServer().execute(() ->
                SectionRenderManager.getInstance().onPlayerChangeDimension(player)
        );
    }
}