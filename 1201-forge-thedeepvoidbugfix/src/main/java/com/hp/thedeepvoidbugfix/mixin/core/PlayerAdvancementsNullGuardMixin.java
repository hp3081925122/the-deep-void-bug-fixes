package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.Criterion;
import net.minecraft.server.PlayerAdvancements;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;

/**
 * 修复 MCR-31：在 PlayerAdvancements 入口处防御 null Advancement，
 * 返回已完成（isDone == true）的安全占位 AdvancementProgress，统一根治全模组进度空指针崩溃。
 */
@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsNullGuardMixin {

    @Unique
    private static final String TDV_MISSING_CRITERION = "tdvbugfix_missing";

    @Inject(method = "getOrStartProgress", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardNullAdvancementProgress(@Nullable Advancement advancement, CallbackInfoReturnable<AdvancementProgress> cir) {
        if (advancement == null && TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            AdvancementProgress done = new AdvancementProgress();
            done.update(
                    Collections.singletonMap(TDV_MISSING_CRITERION, new Criterion()),
                    new String[][]{{TDV_MISSING_CRITERION}}
            );
            done.grantProgress(TDV_MISSING_CRITERION);
            cir.setReturnValue(done);
        }
    }

    @Inject(method = "award", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardNullAward(@Nullable Advancement advancement, String criterionKey, CallbackInfoReturnable<Boolean> cir) {
        if (advancement == null && TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "revoke", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardNullRevoke(@Nullable Advancement advancement, String criterionKey, CallbackInfoReturnable<Boolean> cir) {
        if (advancement == null && TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            cir.setReturnValue(false);
        }
    }
}
