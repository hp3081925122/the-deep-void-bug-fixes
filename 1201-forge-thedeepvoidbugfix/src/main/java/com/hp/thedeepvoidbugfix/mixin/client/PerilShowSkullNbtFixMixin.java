package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.procedures.PerilShowSkull1Procedure;
import net.sombrius.thedeepvoid.procedures.PerilShowSkull2Procedure;
import net.sombrius.thedeepvoid.procedures.PerilShowSkull3Procedure;
import net.sombrius.thedeepvoid.procedures.PerilShowSkull4Procedure;
import net.sombrius.thedeepvoid.procedures.PerilShowSkull5Procedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 PerilShowSkull1~5Procedure 在只读 HUD 渲染帧调用 ItemStack.getOrCreateTag() 污染干净物品 NBT 的缺陷（MCR-22）。
 */
@Mixin({
        PerilShowSkull1Procedure.class,
        PerilShowSkull2Procedure.class,
        PerilShowSkull3Procedure.class,
        PerilShowSkull4Procedure.class,
        PerilShowSkull5Procedure.class
})
public abstract class PerilShowSkullNbtFixMixin {

    @Unique
    private static final CompoundTag TDV_EMPTY_READONLY_TAG = new CompoundTag();

    @Redirect(
            method = "execute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrCreateTag()Lnet/minecraft/nbt/CompoundTag;"),
            require = 0
    )
    private static CompoundTag tdvbugfix$readOnlyTag(ItemStack stack) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return stack.getOrCreateTag();
        }
        CompoundTag tag = stack.getTag();
        return tag != null ? tag : TDV_EMPTY_READONLY_TAG;
    }
}
