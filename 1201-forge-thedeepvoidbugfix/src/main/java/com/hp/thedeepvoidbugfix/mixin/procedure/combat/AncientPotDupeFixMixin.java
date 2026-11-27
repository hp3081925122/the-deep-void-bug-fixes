package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.AncientPotBlockOnBlockRightClickedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.atomic.AtomicReference;

/**
 * 修复古罐（Ancient Pot）右键存物漏洞：
 * 1. 增加 !world.isClientSide() 服务端守卫并消除客户端直引；
 * 2. 改用 ItemStack.isSameItemSameTags 严格校验物品与 NBT 一致性，阻断高 NBT 物品覆写刷物。
 */
@Mixin(AncientPotBlockOnBlockRightClickedProcedure.class)
public abstract class AncientPotDupeFixMixin {

    @Inject(
            method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixAncientPotRightClick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null || world.isClientSide()) {
            return;
        }
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        if (living.hasEffect(TheDeepVoidModMobEffects.WEAVER_CURSE.get())) {
            return;
        }
        ItemStack held = living.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockEntity be = world.getBlockEntity(pos);
        if (be == null) {
            return;
        }
        AtomicReference<IItemHandler> handlerRef = new AtomicReference<>();
        be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handlerRef::set);
        if (!(handlerRef.get() instanceof IItemHandlerModifiable handler) || handler.getSlots() <= 0) {
            return;
        }

        ItemStack stored = handler.getStackInSlot(0);
        boolean isCreative = entity instanceof Player player && player.getAbilities().instabuild;

        if (stored.isEmpty()) {
            handler.setStackInSlot(0, held.copyWithCount(1));
            be.setChanged();
            if (!isCreative) {
                held.shrink(1);
            }
            tdvbugfix$playInsertFx(world, pos, x, y, z);
        } else if (ItemStack.isSameItemSameTags(stored, held)
                && stored.getCount() < Math.min(stored.getMaxStackSize(), handler.getSlotLimit(0))) {
            handler.setStackInSlot(0, stored.copyWithCount(stored.getCount() + 1));
            be.setChanged();
            if (!isCreative) {
                held.shrink(1);
            }
            tdvbugfix$playInsertFx(world, pos, x, y, z);
        } else if (world instanceof Level level) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("block.decorated_pot.place"));
            if (sound != null) {
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
        }
    }

    @Unique
    private static void tdvbugfix$playInsertFx(LevelAccessor world, BlockPos pos, double x, double y, double z) {
        if (world instanceof Level level) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.item.pickup"));
            if (sound != null) {
                float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.1);
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, pitch);
            }
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.POOF, x + 0.5, y + 0.6, z + 0.5, 3, 0.0, 0.1, 0.0, 0.1);
        }
    }
}
