package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.sombrius.thedeepvoid.procedures.NervesOfSteelItemInInventoryTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-22：消除 NervesOfSteelItemInInventoryTickProcedure 在无 Tag 或待机未拉弓时的每 tick 写 NBT 风暴，
 * 同时完整保留蓄力 35 tick 提示音与 35~37 tick 完美时机发光切换逻辑。
 */
@Mixin(value = NervesOfSteelItemInInventoryTickProcedure.class, remap = false)
public abstract class NervesOfSteelTickNbtMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$avoidIdleNervesOfSteelNbtWrites(
            LevelAccessor world,
            Entity entity,
            ItemStack stack,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || stack == null || stack.isEmpty() || !stack.hasTag()) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        Item selfItem = stack.getItem();
        Item useItem = entity instanceof LivingEntity living ? living.getUseItem().getItem() : ItemStack.EMPTY.getItem();
        double pulling = tag.getDouble("pulling");

        if (useItem != selfItem && pulling > 0.0) {
            tag.putDouble("pulling", 0.0);
            pulling = 0.0;
        }

        boolean holding = entity instanceof LivingEntity living
                && (living.getMainHandItem().getItem() == selfItem || living.getOffhandItem().getItem() == selfItem);
        if (!holding) {
            return;
        }

        if (tag.getBoolean("loading")) {
            if (useItem == selfItem && pulling < 60.0) {
                double nextPull = pulling + 1.0;
                tag.putDouble("pulling", nextPull);
                if (nextPull == 35.0 && world instanceof Level level) {
                    if (!level.isClientSide()) {
                        level.playSound(
                                null,
                                BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()),
                                SoundEvents.ARROW_HIT_PLAYER,
                                SoundSource.PLAYERS,
                                0.4F,
                                1.2F
                        );
                    } else {
                        level.playLocalSound(
                                entity.getX(),
                                entity.getY(),
                                entity.getZ(),
                                SoundEvents.ARROW_HIT_PLAYER,
                                SoundSource.PLAYERS,
                                0.4F,
                                1.2F,
                                false
                        );
                    }
                }
                double targetGlow = (nextPull >= 35.0 && nextPull <= 37.0) ? 1.0 : 0.0;
                if (tag.getDouble("glow") != targetGlow) {
                    tag.putDouble("glow", targetGlow);
                }
            }
        } else {
            if (pulling != 0.0) {
                tag.putDouble("pulling", 0.0);
            }
            if (tag.getDouble("glow") != 0.0) {
                tag.putDouble("glow", 0.0);
            }
        }
    }
}
