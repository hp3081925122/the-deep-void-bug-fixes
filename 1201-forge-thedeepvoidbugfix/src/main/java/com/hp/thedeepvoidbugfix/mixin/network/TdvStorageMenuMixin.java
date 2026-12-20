package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 同坐标重新放置相同方块、失效后重建物品能力都必须关闭旧菜单。 */
@Pseudo
@Mixin(value = SoulForgeGUIMenu.class, targets = {
        "net.sombrius.thedeepvoid.world.inventory.FishTrapBoneMenu",
        "net.sombrius.thedeepvoid.world.inventory.FishTrapMenu"
})
public abstract class TdvStorageMenuMixin {
    @Shadow(remap = false) @Final public Player entity;
    @Shadow(remap = false) @Final public Level world;
    @Shadow(remap = false) private boolean bound;
    @Shadow(remap = false) private BlockEntity boundBlockEntity;
    @Shadow(remap = false) private IItemHandler internal;

    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$validateBinding(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            cir.setReturnValue(player != null && player == entity && player.level() == world
                    && player.isAlive() && !player.isSpectator() && bound
                    && boundBlockEntity instanceof RandomizableContainerBlockEntity storage
                    && !storage.isRemoved() && storage.getLevel() == world && world.hasChunkAt(storage.getBlockPos())
                    && storage.stillValid(player)
                    && storage.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null) == internal);
        }
    }
}
