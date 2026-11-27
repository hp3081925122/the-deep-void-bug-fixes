package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.entity.BloodthirstyClawsBloodSpitEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.BloodthirstyClawsEntitySwingsItemProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 BloodthirstyClawsEntitySwingsItemProcedure 的 MCR-54 动态随机循环边界与重复构造 RandomSource。
 */
@Mixin(BloodthirstyClawsEntitySwingsItemProcedure.class)
public abstract class BloodthirstyClawsSwingMcr54FixMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_FLESH_PLACE =
            new ResourceLocation("the_deep_void", "flesh_block_place");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixBloodthirstyClawsSwing(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            ItemStack itemstack,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null || itemstack == null || itemstack.isEmpty()) {
            return;
        }
        if (entity instanceof Player player && player.getCooldowns().isOnCooldown(itemstack.getItem())) {
            return;
        }
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(itemstack.getItem(), 30);
        }

        if (world instanceof ServerLevel serverLevel) {
            RandomSource random = serverLevel.getRandom();
            int spitCount = Mth.nextInt(random, 1, 4);
            Vec3 look = entity.getLookAngle();
            for (int i = 0; i < spitCount; i++) {
                BloodthirstyClawsBloodSpitEntity spit = new BloodthirstyClawsBloodSpitEntity(
                        TheDeepVoidModEntities.BLOODTHIRSTY_CLAWS_BLOOD_SPIT.get(), serverLevel);
                spit.setOwner(entity);
                spit.setBaseDamage(2.0F);
                spit.setKnockback(0);
                spit.setSilent(true);
                spit.setPos(entity.getX(), entity.getEyeY() - 0.1, entity.getZ());
                spit.shoot(look.x, look.y, look.z, 1.6F, 6.0F);
                serverLevel.addFreshEntity(spit);
            }

            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_FLESH_PLACE);
            if (sound != null) {
                serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 1.0F, 1.1F);
            }
        }
    }
}
