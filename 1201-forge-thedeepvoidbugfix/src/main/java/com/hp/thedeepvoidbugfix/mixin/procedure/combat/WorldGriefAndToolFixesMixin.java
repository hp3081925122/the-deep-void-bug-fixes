package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.ActiveFleshBlockTickProcedure;
import net.sombrius.thedeepvoid.procedures.PlantDestroyedByPlayerProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerRightClicksInNetherProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerStripsRottenLogProcedure;
import net.sombrius.thedeepvoid.procedures.RottenGrassPlantDestroyedByPlayerProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * 修复刷液与容器/基岩覆盖破块保护以及 MCR-08/23 标准工具动作与耐久扣除：
 * 1. PlayerRightClicksInNetherProcedure：正确消耗桶并用 canMobBreakBlock 与可替换校验防覆盖基岩/箱子；
 * 2. ActiveFleshBlockTickProcedure：服务端守卫且仅在 canMobBreakBlock 允许时覆盖，防吞箱子/潜影盒/信标；
 * 3. PlayerStripsRottenLogProcedure、PlantDestroyedByPlayerProcedure、RottenGrassPlantDestroyedByPlayerProcedure：
 *    改用标准 ToolActions/标签 与 safeHurtAndBreak。
 */
public final class WorldGriefAndToolFixesMixin {

    private WorldGriefAndToolFixesMixin() {
    }

    @Mixin(PlayerRightClicksInNetherProcedure.class)
    public static abstract class PlayerRightClicksInNetherMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/core/Direction;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixNetherLiquidBuckets(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Direction direction,
                Entity entity,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || direction == null || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (event != null && event.isCanceled()) {
                return;
            }
            if (!living.level().dimension().equals(Level.NETHER) || !(world instanceof Level level)) {
                return;
            }

            ItemStack main = living.getMainHandItem();
            boolean isLiquidVoid = main.is(TheDeepVoidModItems.LIQUID_VOID_BUCKET.get());
            boolean isLiquidIchor = main.is(TheDeepVoidModItems.LIQUID_ICHOR_BUCKET.get());
            if (!isLiquidVoid && !isLiquidIchor) {
                return;
            }

            BlockPos clickedPos = BlockPos.containing(x, y, z);
            BlockPos targetPos = clickedPos.relative(direction);
            BlockState targetState = level.getBlockState(targetPos);
            // 仅允许向空气或可替换非容器非不可破坏方块倾倒液体，彻底禁止覆盖基岩与箱子
            if (!(targetState.isAir() || targetState.canBeReplaced())
                    || targetState.hasBlockEntity()
                    || targetState.getDestroySpeed(level, targetPos) < 0.0F
                    || !TdvBugFixHelper.canMobBreakBlock(level, targetPos)) {
                return;
            }

            Block fluidBlock = isLiquidVoid ? TheDeepVoidModBlocks.LIQUID_VOID.get() : TheDeepVoidModBlocks.LIQUID_ICHOR.get();
            level.setBlock(targetPos, fluidBlock.defaultBlockState(), 3);

            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(isLiquidVoid ? "item.bucket.empty" : "item.bucket.empty_lava"));
            if (sound != null) {
                level.playSound(null, clickedPos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            }

            // 生存模式正确回收为空桶，堵死下界无限刷液体漏洞
            if (!(living instanceof Player player && player.getAbilities().instabuild)) {
                if (main.getCount() <= 1) {
                    living.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                } else {
                    main.shrink(1);
                    if (living instanceof Player player) {
                        net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.BUCKET));
                    }
                }
            }
        }
    }

    @Mixin(ActiveFleshBlockTickProcedure.class)
    public static abstract class ActiveFleshBlockTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixActiveFleshTick(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!TdvBugFixConfig.isMobBlockBreakingProtectionEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(world instanceof Level level)) {
                return;
            }

            BlockPos selfPos = BlockPos.containing(x, y, z);
            if (DeepVoidConfigConfiguration.STOPACTIVEBLOCKGENERATION.get()) {
                tdvbugfix$convertSelf(level, selfPos);
                return;
            }

            BlockPos abovePos = selfPos.above();
            BlockPos belowPos = selfPos.below();
            var fleshPlantsTag = BlockTags.create(new ResourceLocation("the_deep_void:flesh_plants"));
            BlockState aboveState = level.getBlockState(abovePos);
            BlockState belowState = level.getBlockState(belowPos);

            boolean aboveBlocked = aboveState.canOcclude() || aboveState.is(fleshPlantsTag);
            boolean belowBlocked = belowState.canOcclude() || belowState.is(fleshPlantsTag);
            if (aboveBlocked && belowBlocked) {
                tdvbugfix$convertSelf(level, selfPos);
                return;
            }

            if (!aboveState.canOcclude() && tdvbugfix$canSafelyGrowAt(level, abovePos)) {
                if (Math.random() < 0.2) {
                    level.setBlock(abovePos, TheDeepVoidModBlocks.PEEPING_STEM.get().defaultBlockState(), 3);
                    tdvbugfix$convertSelf(level, selfPos);
                } else if (Math.random() < 0.4) {
                    level.setBlock(abovePos, TheDeepVoidModBlocks.TENDRILS.get().defaultBlockState(), 3);
                    tdvbugfix$convertSelf(level, selfPos);
                } else if (Math.random() < 0.2) {
                    level.setBlock(abovePos, TheDeepVoidModBlocks.PUS_FLOWER.get().defaultBlockState(), 3);
                    tdvbugfix$convertSelf(level, selfPos);
                } else if (Math.random() < 0.2) {
                    level.setBlock(abovePos, TheDeepVoidModBlocks.GORE_STEMS.get().defaultBlockState(), 3);
                    tdvbugfix$convertSelf(level, selfPos);
                } else if (Math.random() < 0.1) {
                    level.setBlock(abovePos, TheDeepVoidModBlocks.TEETH.get().defaultBlockState(), 3);
                    tdvbugfix$convertSelf(level, selfPos);
                }
            }

            if (!belowState.canOcclude() && tdvbugfix$canSafelyGrowAt(level, belowPos)) {
                if (Math.random() < 0.4) {
                    level.setBlock(belowPos, TheDeepVoidModBlocks.EYE_VINE_STEM.get().defaultBlockState(), 3);
                } else if (Math.random() < 0.4) {
                    for (int depth = 1; depth <= 5; depth++) {
                        BlockPos vinePos = selfPos.below(depth);
                        if (!tdvbugfix$canSafelyGrowAt(level, vinePos)) {
                            break;
                        }
                        Block vine = Math.random() < 0.5 ? TheDeepVoidModBlocks.TENDONS.get() : TheDeepVoidModBlocks.EYE_TENDONS.get();
                        level.setBlock(vinePos, vine.defaultBlockState(), 3);
                    }
                }
                tdvbugfix$convertSelf(level, selfPos);
            }
        }

        @Unique
        private static boolean tdvbugfix$canSafelyGrowAt(Level level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            // 仅允许向空气/可替换位置生长，并经 canMobBreakBlock 保护箱子/潜影盒/信标与不可破坏方块
            return (state.isAir() || state.canBeReplaced()) && TdvBugFixHelper.canMobBreakBlock(level, pos);
        }

        @Unique
        private static void tdvbugfix$convertSelf(Level level, BlockPos pos) {
            Block next = Math.random() < 0.2 ? TheDeepVoidModBlocks.PUSTULENT_FLESH_BLOCK.get() : TheDeepVoidModBlocks.FLESH_BLOCK.get();
            level.setBlock(pos, next.defaultBlockState(), 3);
        }
    }

    @Mixin(PlayerStripsRottenLogProcedure.class)
    public static abstract class PlayerStripsRottenLogMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixStripRottenLog(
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
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (event != null && event.isCanceled()) {
                return;
            }

            BlockPos pos = BlockPos.containing(x, y, z);
            BlockState oldState = world.getBlockState(pos);
            Block block = oldState.getBlock();
            ItemStack main = living.getMainHandItem();
            ItemStack off = living.getOffhandItem();

            boolean mainPick = TdvBugFixHelper.hasPickaxeCapability(main);
            boolean offPick = TdvBugFixHelper.hasPickaxeCapability(off);
            if ((block == TheDeepVoidModBlocks.ROTTEN_LOG.get() || block == TheDeepVoidModBlocks.ROTTEN_WOOD.get()) && (mainPick || offPick)) {
                Block targetBlock = block == TheDeepVoidModBlocks.ROTTEN_LOG.get()
                        ? TheDeepVoidModBlocks.STRIPPED_ROTTEN_LOG.get()
                        : TheDeepVoidModBlocks.STRIPPED_ROTTEN_WOOD.get();
                BlockState newState = tdvbugfix$copyProperties(oldState, targetBlock.defaultBlockState());
                if (!world.isClientSide()) {
                    world.setBlock(pos, newState, 3);
                    TdvBugFixHelper.safeHurtAndBreak(mainPick ? main : off, 1, living);
                }
                tdvbugfix$playToolSound(world, x, y, z, "ui.stonecutter.take_result");
                living.swing(mainPick ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
                return;
            }

            boolean mainShovel = main.is(TheDeepVoidModItems.GRAVEDIGGER_SHOVEL.get());
            boolean offShovel = off.is(TheDeepVoidModItems.GRAVEDIGGER_SHOVEL.get());
            if (!mainShovel && !offShovel) {
                return;
            }

            Block replacement = null;
            if (block == TheDeepVoidModBlocks.BLOCK_OF_BONE_PILE.get()
                    || block == TheDeepVoidModBlocks.MOSSY_BONE_PILE.get()
                    || block == TheDeepVoidModBlocks.BLOCK_OF_SKULL_PILE.get()) {
                replacement = TheDeepVoidModBlocks.BLOCK_OF_OLD_SHATTERED_BONE.get();
            } else if (block == TheDeepVoidModBlocks.BLOCK_OF_ROTTEN_BONE_PILE.get()) {
                replacement = TheDeepVoidModBlocks.BLOCK_OF_ROTTEN_SHATTERED_BONE.get();
            } else if (block == TheDeepVoidModBlocks.BLOCK_OF_BONE.get()) {
                replacement = TheDeepVoidModBlocks.BLOCK_OF_SHATTERED_BONE.get();
            }

            if (replacement != null) {
                if (!world.isClientSide()) {
                    world.setBlock(pos, replacement.defaultBlockState(), 3);
                    TdvBugFixHelper.safeHurtAndBreak(mainShovel ? main : off, 1, living);
                }
                tdvbugfix$playToolSound(world, x, y, z, "the_deep_void:gravedigger_shovel_use");
                living.swing(mainShovel ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            }
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        @Unique
        private static BlockState tdvbugfix$copyProperties(BlockState source, BlockState target) {
            BlockState result = target;
            for (Map.Entry<Property<?>, Comparable<?>> entry : source.getValues().entrySet()) {
                Property targetProp = result.getBlock().getStateDefinition().getProperty(entry.getKey().getName());
                if (targetProp != null && result.hasProperty(targetProp)) {
                    try {
                        result = result.setValue(targetProp, (Comparable) entry.getValue());
                    } catch (Exception ignored) {
                    }
                }
            }
            return result;
        }

        @Unique
        private static void tdvbugfix$playToolSound(LevelAccessor world, double x, double y, double z, String id) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound == null) {
                    return;
                }
                float pitch = (float) Mth.nextDouble(level.getRandom(), 0.8, 1.0);
                if (!level.isClientSide()) {
                    level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.BLOCKS, 0.4F, pitch);
                } else {
                    level.playLocalSound(x, y, z, sound, SoundSource.BLOCKS, 0.4F, pitch, false);
                }
            }
        }
    }

    @Mixin(PlantDestroyedByPlayerProcedure.class)
    public static abstract class PlantDestroyedByPlayerMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixPlantShears(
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
            if (living instanceof Player p && p.isCreative()) {
                return;
            }
            ItemStack held = living.getMainHandItem();
            // 使用标准 ToolActions.SHEARS_DIG 与 Tags.Items.SHEARS，兼容所有模组剪刀（MCR-08）
            boolean shears = held.is(Tags.Items.SHEARS) || TdvBugFixHelper.hasToolAction(held, ToolActions.SHEARS_DIG);
            if (!shears && !(TdvBugFixHelper.has1996Content() && held.getEnchantmentLevel(Enchantments.SILK_TOUCH) > 0)) {
                return;
            }

            Block broken = serverLevel.getBlockState(BlockPos.containing(x, y, z)).getBlock();
            if (broken == TheDeepVoidModBlocks.CAVE_GROWTH.get()
                    || broken == TheDeepVoidModBlocks.HANGING_MARROW.get()
                    || broken == TheDeepVoidModBlocks.DESOLATE_GROWTH.get()
                    || broken == TheDeepVoidModBlocks.DESOLATE_LICHEN.get()
                    || broken == TheDeepVoidModBlocks.OVERGROWN_GLOOM_GROWTH.get()
                    || broken == TheDeepVoidModBlocks.VOID_ROOTS.get()
                    || broken == TheDeepVoidModBlocks.VOID_FERN.get()
                    || broken == TheDeepVoidModBlocks.CONNECTED_MARROW.get()
                    || broken == TheDeepVoidModBlocks.ASHEN_VOID_FERN.get()
                    || broken == TheDeepVoidModBlocks.GOO_GROWTH.get()
                    || broken == TheDeepVoidModBlocks.VOID_GROWTH.get()
                    || broken == TheDeepVoidModBlocks.TENDONS.get()
                    || broken == TheDeepVoidModBlocks.EYE_TENDONS.get()
                    || (TdvBugFixHelper.has1996Content() && broken == TheDeepVoidModBlocks.PROTRUDING_MARROW.get())) {
                ItemEntity drop = new ItemEntity(serverLevel, x + 0.5, y + 0.5, z + 0.5, new ItemStack(broken));
                drop.setPickUpDelay(10);
                serverLevel.addFreshEntity(drop);
                if (shears) {
                    TdvBugFixHelper.safeHurtAndBreak(held, 1, living);
                }
            }
        }
    }

    @Mixin(RottenGrassPlantDestroyedByPlayerProcedure.class)
    public static abstract class RottenGrassPlantDestroyedByPlayerMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixRottenGrassShears(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (living instanceof Player p && p.isCreative()) {
                return;
            }
            ItemStack held = living.getMainHandItem();
            if (!held.is(Tags.Items.SHEARS) && !TdvBugFixHelper.hasToolAction(held, ToolActions.SHEARS_DIG)) {
                return;
            }
            ItemEntity drop = new ItemEntity(serverLevel, x + 0.5, y + 0.5, z + 0.5, new ItemStack(TheDeepVoidModBlocks.ROTTEN_GRASS.get()));
            drop.setPickUpDelay(10);
            serverLevel.addFreshEntity(drop);
            TdvBugFixHelper.safeHurtAndBreak(held, 1, living);
        }
    }
}
