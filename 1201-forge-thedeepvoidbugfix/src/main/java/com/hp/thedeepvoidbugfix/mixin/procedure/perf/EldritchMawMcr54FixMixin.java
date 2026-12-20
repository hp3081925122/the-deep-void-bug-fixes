package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.VoidPelletEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEnchantments;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.item.EldritchMawItem;
import net.sombrius.thedeepvoid.procedures.EldritchMawRightClickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 EldritchMawRightClickProcedure 的 3 处 MCR-54 动态随机循环边界、延迟回调缺存活校验与音频随机源问题。
 */
@Mixin(EldritchMawRightClickProcedure.class)
public abstract class EldritchMawMcr54FixMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_SHOOT = new ResourceLocation("the_deep_void", "eldritch_maw_shoot");
    @Unique
    private static final ResourceLocation TDV_SOUND_PUMP = new ResourceLocation("the_deep_void", "eldritch_maw_pump");
    @Unique
    private static final ResourceLocation TDV_SOUND_SOUL = new ResourceLocation("particle.soul_escape");
    @Unique
    private static final ResourceLocation TDV_SOUND_BITE = new ResourceLocation("entity.fox.bite");
    @Unique
    private static final ResourceLocation TDV_SOUND_FLESH = new ResourceLocation("the_deep_void", "flesh");
    @Unique
    private static final ResourceKey<net.minecraft.world.damagesource.DamageType> TDV_DMG_VOID_ENERGY =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void", "void_energy"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixEldritchMaw(
            LevelAccessor world,
            Entity entity,
            ItemStack itemstack,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || !(entity instanceof LivingEntity living) || itemstack == null || itemstack.isEmpty()) {
            return;
        }
        if (living.getMainHandItem().getItem() != itemstack.getItem()) {
            return;
        }

        double shots = itemstack.hasTag() ? itemstack.getTag().getDouble("shot") : 0.0;
        boolean offCooldown = !(entity instanceof Player player)
                || !player.getCooldowns().isOnCooldown(itemstack.getItem());
        boolean hasMarksman = EnchantmentHelper.getItemEnchantmentLevel(TheDeepVoidModEnchantments.MARKSMAN.get(), itemstack) != 0;

        if (shots > 0.0 && offCooldown) {
            CompoundTag tag = itemstack.getOrCreateTag();
            tag.putDouble("shot", shots - 1.0);
            if (entity instanceof Player player) {
                player.getCooldowns().addCooldown(itemstack.getItem(), hasMarksman && !TdvBugFixHelper.has1996Content() ? 45 : 25);
            }
            if (itemstack.getItem() instanceof EldritchMawItem) {
                tag.putString("geckoAnim", "animation.eldritchMouth_shoot");
            }
            if (!hasMarksman) {
                entity.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(entity.getYRot() + 180.0F)) * -0.5,
                        Math.sin(Math.toRadians(-entity.getXRot())) * -1.0,
                        Math.cos(Math.toRadians(entity.getYRot())) * -0.5
                ));
            }

            if (world instanceof ServerLevel serverLevel) {
                RandomSource random = serverLevel.getRandom();
                float baseDmg = (float) (DeepVoidConfigConfiguration.ELDRITCHMAW.get()
                        * TdvBugFixHelper.firstShotMultiplier(itemstack, shots, 12));
                for (int i = 0; i < 5; i++) {
                    tdvbugfix$fireVoidPellet(serverLevel, entity, baseDmg, 14.0F);
                }
                tdvbugfix$fireVoidPellet(serverLevel, entity, baseDmg, 5.0F);

                BlockPos pos = entity.blockPosition();
                SoundEvent shootSound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SHOOT);
                if (shootSound != null) {
                    serverLevel.playSound(null, pos, shootSound, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(random, 0.85, 1.1));
                }

                // 前置求值循环次数（MCR-54）
                SoundEvent soulSound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SOUL);
                if (soulSound != null) {
                    int soulCount = Mth.nextInt(random, 2, 4);
                    for (int i = 0; i < soulCount; i++) {
                        serverLevel.playSound(null, pos, soulSound, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(random, 0.85, 1.1));
                    }
                }

                TheDeepVoidMod.queueServerWork(15, () -> {
                    if (entity.isAlive() && !entity.isRemoved()) {
                        SoundEvent pump = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_PUMP);
                        if (pump != null) {
                            serverLevel.playSound(null, entity.blockPosition(), pump, SoundSource.PLAYERS, 1.0F, 1.0F);
                        }
                    }
                });
            }
            return;
        }

        if (shots <= 0.0 && offCooldown) {
            if (entity instanceof Player player) {
                player.getCooldowns().addCooldown(itemstack.getItem(), 35);
            }
            CompoundTag tag = itemstack.getOrCreateTag();
            tag.putDouble("shot", 12.0);
            if (itemstack.getItem() instanceof EldritchMawItem) {
                tag.putString("geckoAnim", "animation.eldritchMouth_reload");
            }

            if (world instanceof ServerLevel serverLevel) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 4, false, false));

                TheDeepVoidMod.queueServerWork(15, () -> {
                    if (!living.isAlive() || living.isRemoved()) {
                        return;
                    }
                    tdvbugfix$playReloadSounds(serverLevel, living);
                    float dmg = tdvbugfix$hasFullGunslinger(living) ? 4.0F : 8.0F;
                    living.hurt(
                            new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC)),
                            dmg
                    );
                });

                TheDeepVoidMod.queueServerWork(20, () -> {
                    if (!living.isAlive() || living.isRemoved()) {
                        return;
                    }
                    tdvbugfix$playReloadSounds(serverLevel, living);
                    float dmg = tdvbugfix$hasFullGunslinger(living) ? 2.0F : 4.0F;
                    living.hurt(
                            new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TDV_DMG_VOID_ENERGY)),
                            dmg
                    );
                });

                TheDeepVoidMod.queueServerWork(28, () -> {
                    if (living.isAlive() && !living.isRemoved()) {
                        SoundEvent pump = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_PUMP);
                        if (pump != null) {
                            serverLevel.playSound(null, living.blockPosition(), pump, SoundSource.PLAYERS, 1.0F, 1.0F);
                        }
                    }
                });
            }
        }
    }

    @Unique
    private static void tdvbugfix$fireVoidPellet(Level level, Entity shooter, float damage, float inaccuracy) {
        VoidPelletEntity pellet = new VoidPelletEntity(TheDeepVoidModEntities.VOID_PELLET.get(), level);
        pellet.setOwner(shooter);
        pellet.setBaseDamage(damage);
        pellet.setKnockback(0);
        pellet.setSilent(true);
        pellet.setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
        Vec3 look = shooter.getLookAngle();
        pellet.shoot(look.x, look.y, look.z, 3.0F, inaccuracy);
        level.addFreshEntity(pellet);
    }

    @Unique
    private static void tdvbugfix$playReloadSounds(ServerLevel level, Entity entity) {
        RandomSource random = level.getRandom();
        BlockPos pos = entity.blockPosition();
        SoundEvent bite = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_BITE);
        if (bite != null) {
            level.playSound(null, pos, bite, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(random, 0.75, 0.8));
        }
        SoundEvent flesh = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_FLESH);
        if (flesh != null) {
            level.playSound(null, pos, flesh, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(random, 0.9, 1.0));
        }
        // 前置求值循环次数（MCR-54）
        SoundEvent soul = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SOUL);
        if (soul != null) {
            int count = Mth.nextInt(random, 1, 3);
            for (int i = 0; i < count; i++) {
                level.playSound(null, pos, soul, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(random, 0.85, 1.1));
            }
        }
    }

    @Unique
    private static boolean tdvbugfix$hasFullGunslinger(LivingEntity living) {
        return living.getItemBySlot(EquipmentSlot.HEAD).getItem() == TheDeepVoidModItems.GUNSLINGER_HELMET.get()
                && living.getItemBySlot(EquipmentSlot.CHEST).getItem() == TheDeepVoidModItems.GUNSLINGER_CHESTPLATE.get()
                && living.getItemBySlot(EquipmentSlot.LEGS).getItem() == TheDeepVoidModItems.GUNSLINGER_LEGGINGS.get()
                && living.getItemBySlot(EquipmentSlot.FEET).getItem() == TheDeepVoidModItems.GUNSLINGER_BOOTS.get();
    }
}
