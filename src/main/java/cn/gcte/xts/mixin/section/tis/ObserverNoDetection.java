package cn.gcte.xts.mixin.section.tis;

import cn.gcte.xts.api.rulesection.v0.SectionRulesManager;
import cn.gcte.xts.rules.XTSRules;
import com.moulberry.mixinconstraints.annotations.IfModLoaded;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.ObserverBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author XiaotianMCX
 */
@IfModLoaded("carpet-tis-addition")
@Mixin(value = ObserverBlock.class, priority = 1100)
public abstract class ObserverNoDetection {

    @Inject(
            method = "startSignal",
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            order = 100 // make sure this runs before TIS's ObserverBlockMixin
    )
    private void xts$observerOverride(LevelReader levelReader, ScheduledTickAccess scheduledTickAccess, BlockPos blockPos, CallbackInfo ci) {
        if (!XTSRules.enabledSections() || !(levelReader instanceof Level level)) {
            return;
        }

        Object v = SectionRulesManager.getInstance().getValue(
                "observerNoDetection", blockPos.getX(), blockPos.getY(), blockPos.getZ(), level.dimension()
        );

        if (!(v instanceof Boolean b)) {
            return;
        }

        var self = (ObserverBlock) (Object) this;

        if (!b) {
            // dirty but we need to do this unless carpet-tis-addition changes their code
            if (!levelReader.isClientSide() && !scheduledTickAccess.getBlockTicks().hasScheduledTick(blockPos, self)) {
                scheduledTickAccess.scheduleTick(blockPos, self, 2);
            }
        }

        ci.cancel();
    }
}