package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.Event;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.BoneCrawlerEggBreakProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 BoneCrawlerEggBreakProcedure 的 MCR-54 动态随机循环边界与 MCR-03 客户端 checkGamemode 直引。
 */
@Mixin(BoneCrawlerEggBreakProcedure.class)
public abstract class BoneCrawlerEggBreakMcr54FixMixin {

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixEggBreakLoop(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (event != null && event.isCanceled()) {
            return;
        }
        if (entity instanceof Player player && player.isCreative()) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        Block block = serverLevel.getBlockState(pos).getBlock();
        if (block != TheDeepVoidModBlocks.BONE_CRAWLER_EGG.get()
                && block != TheDeepVoidModBlocks.BONE_CRAWLER_EGG_GENERATE.get()) {
            return;
        }
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, living.getMainHandItem()) != 0) {
            return;
        }

        RandomSource random = serverLevel.getRandom();
        int count = Mth.nextInt(random, 2, 6);
        for (int i = 0; i < count; i++) {
            Entity baby = TheDeepVoidModEntities.BABY_BONE_CRAWLER.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
            if (baby != null) {
                baby.setYRot(random.nextFloat() * 360.0F);
            }
        }
    }
}
