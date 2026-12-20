package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.network.NetworkHooks;
import net.sombrius.thedeepvoid.block.SoulForgeBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 拒绝失效或上锁的容器，同时保留正常打开后的祭品和鱼笼经验流程。 */
@Pseudo
@Mixin(value = SoulForgeBlock.class, targets = {
        "net.sombrius.thedeepvoid.block.BoneFishTrapBlock",
        "net.sombrius.thedeepvoid.block.DarkSteelFishTrapBlock"
})
public abstract class TdvStorageOpenMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$validateStorage(BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled() || level.isClientSide()) {
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !TdvBugFixHelper.hasActiveNetworkChannel(serverPlayer)
                || player.level() != level || !player.isAlive() || player.isSpectator() || !level.hasChunkAt(pos)
                || !(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity storage)
                || storage.isRemoved() || !storage.getBlockState().is(state.getBlock()) || !storage.stillValid(player)
                || !storage.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent() || !storage.canOpen(player)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Redirect(method = "use", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraftforge/network/NetworkHooks;openScreen(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/MenuProvider;Lnet/minecraft/core/BlockPos;)V"))
    private void tdvbugfix$openRealStorage(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            NetworkHooks.openScreen(player, provider, pos);
        } else if (player.level().getBlockEntity(pos) instanceof RandomizableContainerBlockEntity storage) {
            NetworkHooks.openScreen(player, storage, pos);
        }
    }
}
