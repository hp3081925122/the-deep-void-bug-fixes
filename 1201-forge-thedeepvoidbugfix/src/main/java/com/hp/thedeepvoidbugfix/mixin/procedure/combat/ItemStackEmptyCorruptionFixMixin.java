package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.entity.MimicEntity;
import net.sombrius.thedeepvoid.procedures.GluttonBlockHopperItemEnterProcedure;
import net.sombrius.thedeepvoid.procedures.GluttonBlockHopperProcedure;
import net.sombrius.thedeepvoid.procedures.MimicOnEntityTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 彻底阻断对 JVM 全局单例 ItemStack.EMPTY 调用 setCount(1) 导致的全服容器与存档坏档漏洞：
 * 1. GluttonBlockHopperProcedure；
 * 2. GluttonBlockHopperItemEnterProcedure；
 * 3. MimicOnEntityTickUpdateProcedure（同时消除客户端直引、无端队列泄漏与死尸回血）。
 */
public final class ItemStackEmptyCorruptionFixMixin {

    private ItemStackEmptyCorruptionFixMixin() {
    }

    @Mixin(GluttonBlockHopperProcedure.class)
    public static abstract class GluttonBlockHopperMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixGluttonHopper(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide()) {
                return;
            }
            BlockPos pos = BlockPos.containing(x, y, z);
            BlockEntity be = world.getBlockEntity(pos);
            if (be == null) {
                return;
            }
            AtomicReference<ItemStack> slotRef = new AtomicReference<>(ItemStack.EMPTY);
            be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(h -> {
                if (h.getSlots() > 0) {
                    slotRef.set(h.getStackInSlot(0).copy());
                }
            });
            ItemStack stack = slotRef.get();
            if (stack.isEmpty()) {
                return;
            }

            if (stack.is(ItemTags.create(new ResourceLocation("the_deep_void:glutton_tier1")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "/loot spawn ~ ~ ~ loot the_deep_void:blocks/glutton_tier_1");
            } else if (stack.is(ItemTags.create(new ResourceLocation("the_deep_void:glutton_tier2")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "/loot spawn ~ ~ ~ loot the_deep_void:blocks/glutton_tier_2");
            } else if (stack.is(ItemTags.create(new ResourceLocation("the_deep_void:glutton_tier3")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "/loot spawn ~ ~ ~ loot the_deep_void:blocks/glutton_tier_3");
            } else if (stack.is(ItemTags.create(new ResourceLocation("the_deep_void:glutton_desolate")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "/loot spawn ~ ~ ~ loot the_deep_void:blocks/glutton_desolate_soil");
            } else if (stack.is(ItemTags.create(new ResourceLocation("minecraft:soul_fire_base_blocks")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "/loot spawn ~ ~ ~ loot the_deep_void:blocks/glutton_soul_soil");
            } else if (stack.is(ItemTags.create(new ResourceLocation("the_deep_void:glutton_end")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "/loot spawn ~ ~ ~ loot the_deep_void:blocks/glutton_end");
            } else if (stack.is(ItemTags.create(new ResourceLocation("the_deep_void:glutton_givexp")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "bossLoot");
            } else if (TdvBugFixHelper.has1996Content() && stack.is(ItemTags.create(new ResourceLocation("the_deep_void:glutton_pearl")))) {
                GluttonBlockHopperItemEnterProcedure.execute(world, x, y, z, "/loot spawn ~ ~ ~ loot the_deep_void:blocks/glutton_pearl");
            } else {
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.fox.aggro"));
                    if (sound != null) {
                        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
                    }
                }
                if (world instanceof ServerLevel serverLevel) {
                    ItemEntity drop = new ItemEntity(serverLevel, x + 0.5, y + 1.0, z + 0.5, stack.copy());
                    drop.setPickUpDelay(10);
                    if (!serverLevel.addFreshEntity(drop)) {
                        return;
                    }
                }
                // 直接清空为不可变 ItemStack.EMPTY，严禁对空栈调用 setCount(1)
                be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(h -> {
                    if (h instanceof IItemHandlerModifiable mod && mod.getSlots() > 0) {
                        mod.setStackInSlot(0, ItemStack.EMPTY);
                    }
                });
                if (world instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, x + 0.5, y + 1.0, z + 0.5, 5, 1.0, 1.0, 1.0, 0.1);
                }
            }
        }
    }

    @Mixin(GluttonBlockHopperItemEnterProcedure.class)
    public static abstract class GluttonBlockHopperItemEnterMixin {

        /**
         * 阻断客户端写入 workQueue，避免双端竞态。
         */
        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLjava/lang/String;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$guardClient(LevelAccessor world, double x, double y, double z, String lootCmd, CallbackInfo ci) {
            if (TdvBugFixConfig.isContainerAndPacketFixesEnabled() && (world == null || world.isClientSide())) {
                ci.cancel();
            }
        }

        /**
         * 拦截原代码中 ItemStack.EMPTY.copy().setCount(1) 对空栈单例的污染。
         */
        @Redirect(
                method = "execute",
                at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setCount(I)V")
        )
        private static void tdvbugfix$guardEmptySetCount(ItemStack stack, int count) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                stack.setCount(count);
                return;
            }
            if (!stack.isEmpty()) {
                stack.setCount(count);
            }
        }
    }

    @Mixin(MimicOnEntityTickUpdateProcedure.class)
    public static abstract class MimicOnEntityTickUpdateMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixMimicTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null || world.isClientSide()) {
                return;
            }
            if (!(entity instanceof Mob mob) || !(entity instanceof LivingEntity living)) {
                return;
            }
            LivingEntity target = mob.getTarget();
            if (target == null) {
                return;
            }

            if (entity instanceof MimicEntity mimic && !mimic.getEntityData().get(MimicEntity.DATA_canMove)) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 99, false, false));

                List<Player> farPlayers = world.getEntitiesOfClass(
                        Player.class, AABB.ofSize(new Vec3(x, y, z), 60.0, 60.0, 60.0), p -> true);
                if (!farPlayers.isEmpty()) {
                    farPlayers.sort(Comparator.comparingDouble(p -> p.distanceToSqr(x, y, z)));
                    Player nearest = farPlayers.get(0);
                    entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(nearest.getX(), nearest.getY() + 1.4, nearest.getZ()));
                }

                List<Player> nearPlayers = world.getEntitiesOfClass(
                        Player.class, AABB.ofSize(new Vec3(x, y, z), 12.0, 12.0, 12.0), p -> true);
                if (!nearPlayers.isEmpty()) {
                    nearPlayers.sort(Comparator.comparingDouble(p -> p.distanceToSqr(x, y, z)));
                    Player nearest = nearPlayers.get(0);
                    if (!nearest.isCreative() && !nearest.isSpectator()) {
                        mimic.getEntityData().set(MimicEntity.DATA_canMove, true);
                        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2, false, false));
                    }
                }
            }

            if (target instanceof Player) {
                tdvbugfix$copyArmorSlot(living, target, EquipmentSlot.HEAD);
                tdvbugfix$copyArmorSlot(living, target, EquipmentSlot.CHEST);
                tdvbugfix$copyArmorSlot(living, target, EquipmentSlot.LEGS);
                tdvbugfix$copyArmorSlot(living, target, EquipmentSlot.FEET);

                // 仅在目标手持非空物品时设置数量为 1，绝不修改 ItemStack.EMPTY 单例
                ItemStack targetMain = target.getMainHandItem();
                living.setItemInHand(InteractionHand.MAIN_HAND, targetMain.isEmpty() ? ItemStack.EMPTY : targetMain.copyWithCount(1));
                ItemStack targetOff = target.getOffhandItem();
                living.setItemInHand(InteractionHand.OFF_HAND, targetOff.isEmpty() ? ItemStack.EMPTY : targetOff.copyWithCount(1));

                boolean targetEating = target.getUseItem().getItem().isEdible();
                if (targetEating && !living.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                    InteractionHand eatHand = null;
                    if (living.getMainHandItem().getItem().isEdible()) {
                        eatHand = InteractionHand.MAIN_HAND;
                    } else if (living.getOffhandItem().getItem().isEdible()) {
                        eatHand = InteractionHand.OFF_HAND;
                    }
                    if (eatHand != null) {
                        InteractionHand chosenHand = eatHand;
                        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 32, 3, false, false));
                        living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 32, 99, false, false));
                        tdvbugfix$playEatSound(world, x, y, z, "entity.generic.eat", 0.8, 1.2);
                        TheDeepVoidMod.queueServerWork(10, () -> {
                            if (living.isAlive()) {
                                tdvbugfix$playEatSound(world, living.getX(), living.getY(), living.getZ(), "entity.generic.eat", 0.8, 1.2);
                            }
                        });
                        TheDeepVoidMod.queueServerWork(20, () -> {
                            if (living.isAlive()) {
                                tdvbugfix$playEatSound(world, living.getX(), living.getY(), living.getZ(), "entity.generic.eat", 0.8, 1.2);
                            }
                        });
                        TheDeepVoidMod.queueServerWork(30, () -> {
                            if (living.isAlive()) {
                                tdvbugfix$playEatSound(world, living.getX(), living.getY(), living.getZ(), "entity.generic.eat", 0.8, 1.2);
                            }
                        });
                        TheDeepVoidMod.queueServerWork(32, () -> {
                            if (living.isAlive() && living.getHealth() > 0.0F) {
                                tdvbugfix$playEatSound(world, living.getX(), living.getY(), living.getZ(), "entity.player.burp", 0.9, 1.0);
                                living.heal(8.0F);
                                living.swing(chosenHand, true);
                            }
                        });
                    }
                }
            }
        }

        @Unique
        private static void tdvbugfix$copyArmorSlot(LivingEntity mimic, LivingEntity target, EquipmentSlot slot) {
            ItemStack src = target.getItemBySlot(slot);
            mimic.setItemSlot(slot, src.isEmpty() ? ItemStack.EMPTY : src.copy());
        }

        @Unique
        private static void tdvbugfix$playEatSound(LevelAccessor world, double x, double y, double z, String id, double minPitch, double maxPitch) {
            if (world instanceof Level level && !level.isClientSide()) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), minPitch, maxPitch);
                    level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.HOSTILE, 1.0F, pitch);
                }
            }
        }
    }
}
