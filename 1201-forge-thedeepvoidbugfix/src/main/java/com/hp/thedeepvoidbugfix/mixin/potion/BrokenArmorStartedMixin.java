package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.procedures.BrokenArmorEffectStartedappliedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26 与 1-tick 延迟竞态永久破甲：
 * 1. 移除 queueServerWork(1) 异步竞态，同步立即施加破甲修饰符；
 * 2. 为 getAttribute(ARMOR/ARMOR_TOUGHNESS) 补齐判空；
 * 3. 改用 Operation.MULTIPLY_TOTAL 按配置倍率破甲，换装后依然维持准确百分比。
 */
@Mixin(value = BrokenArmorEffectStartedappliedProcedure.class, remap = false)
public abstract class BrokenArmorStartedMixin {

    @Unique
    private static final UUID TDV_BROKEN_ARMOR_UUID = UUID.fromString("9cceef6b-390b-4032-9fad-e970a9faebbd");
    @Unique
    private static final UUID TDV_BROKEN_TOUGH_UUID = UUID.fromString("746632dc-c636-4bc1-9a2f-1c5f33da9aa1");
    @Unique
    private static final ResourceLocation TDV_SOUND_ITEM_BREAK = new ResourceLocation("entity.item.break");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$syncNullSafeBrokenArmor(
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
        if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        if (world instanceof Level level) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_ITEM_BREAK);
            if (sound != null) {
                float pitch = (float) Mth.nextDouble(level.getRandom(), 0.8, 1.2);
                level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 0.5F, pitch);
            }
        }
        double amp = Mth.clamp(DeepVoidConfigConfiguration.BROKENARMORAMPLIFIER.get(), 0.0, 1.0);
        tdvbugfix$applyMultiply(living, Attributes.ARMOR, TDV_BROKEN_ARMOR_UUID, "brokenArmor", -amp);
        tdvbugfix$applyMultiply(living, Attributes.ARMOR_TOUGHNESS, TDV_BROKEN_TOUGH_UUID, "brokenTough", -amp);
    }

    @Unique
    private static void tdvbugfix$applyMultiply(LivingEntity living, Attribute attribute, UUID uuid, String name, double amount) {
        AttributeInstance inst = living.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
        inst.addTransientModifier(new AttributeModifier(uuid, name, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }
}
