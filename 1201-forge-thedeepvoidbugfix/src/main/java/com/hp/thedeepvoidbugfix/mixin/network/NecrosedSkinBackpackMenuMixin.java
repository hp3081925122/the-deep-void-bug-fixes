package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

/**
 * 修复 MCR-06 与 MCR-13：加固坏死皮背包容器的 stillValid，
 * 拒绝未绑定对象的孤儿菜单，校验手持背包存活/类型与实体交互距离。
 */
@Mixin(NecrosedSkinBackpackGUIMenu.class)
public abstract class NecrosedSkinBackpackMenuMixin {

    @Shadow(remap = false)
    private boolean bound;

    @Shadow(remap = false)
    private Supplier<Boolean> boundItemMatcher;

    @Shadow(remap = false)
    private Entity boundEntity;

    @Shadow(remap = false)
    private BlockEntity boundBlockEntity;

    @Shadow(remap = false)
    private ContainerLevelAccess access;

    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$strictStillValid(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        cir.cancel();
        if (player == null || !player.isAlive() || player.isSpectator() || !this.bound) {
            cir.setReturnValue(false);
            return;
        }
        if (this.boundItemMatcher != null) {
            boolean matched = Boolean.TRUE.equals(this.boundItemMatcher.get());
            boolean holdingBackpack = player.getMainHandItem().is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get())
                    || player.getOffhandItem().is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get());
            cir.setReturnValue(matched && holdingBackpack);
            return;
        }
        if (this.boundBlockEntity != null) {
            cir.setReturnValue(!this.boundBlockEntity.isRemoved()
                    && this.access.evaluate((lvl, pos) ->
                            lvl.getBlockState(pos).is(this.boundBlockEntity.getBlockState().getBlock())
                                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0,
                            true));
            return;
        }
        if (this.boundEntity != null) {
            cir.setReturnValue(this.boundEntity.isAlive()
                    && this.boundEntity.level() == player.level()
                    && this.boundEntity.distanceToSqr(player) <= 64.0);
            return;
        }
        cir.setReturnValue(false);
    }
}
