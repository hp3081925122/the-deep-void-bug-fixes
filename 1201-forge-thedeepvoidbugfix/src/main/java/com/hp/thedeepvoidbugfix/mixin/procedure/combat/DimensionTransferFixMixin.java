package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.AbductorEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.AbductorOnEntityTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.IfPlayerFallsInVoidProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerJoinsWorldProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerRespawnsProcedure;
import net.sombrius.thedeepvoid.procedures.ReturnPortalEntityCollidesInTheBlockProcedure;
import net.sombrius.thedeepvoid.procedures.VoidMirrorRightclickedProcedure;
import net.sombrius.thedeepvoid.procedures.VoidPendantPlayerFinishesUsingItemProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 修复全部 7 处 MCreator 手动发送 WIN_GAME 数据包跨维度传送缺陷（MCR-46）：
 * 全部改用 TdvBugFixHelper.safeChangeDimension，彻底杜绝假终末之诗弹窗；
 * 并同步修复 VoidPendant 双倍 +500 Y 偏移与卡 VOID_CORE、IfPlayerFallsInVoid 吞末地进度、
 * ReturnPortal 客户端写队列与重复强传、以及 PlayerRespawns 2000³ 实体扫描问题。
 */
public final class DimensionTransferFixMixin {

    private DimensionTransferFixMixin() {
    }

    @Mixin(AbductorOnEntityTickUpdateProcedure.class)
    public static abstract class AbductorTickMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixAbductorTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof AbductorEntity abductor)) {
                return;
            }

            Vec3 center = new Vec3(x, y, z);
            for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(1.0), Player::isAlive)) {
                if (!p.isCreative() && !p.isSpectator() && p.getVehicle() == null && Math.random() < 0.05) {
                    p.startRiding(abductor);
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 3, false, false));
                    p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 3, false, false));
                }
            }

            if (abductor.isVehicle() && !abductor.getEntityData().get(AbductorEntity.DATA_playerAbducted)) {
                abductor.getEntityData().set(AbductorEntity.DATA_playerAbducted, true);
            }

            if (abductor.getEntityData().get(AbductorEntity.DATA_playerAbducted)) {
                abductor.getEntityData().set(AbductorEntity.DATA_playerAbducted, false);
                TheDeepVoidMod.queueServerWork(60, () -> {
                    if (!abductor.isAlive() || abductor.getHealth() <= 0.0F) {
                        return;
                    }
                    Vec3 pos = abductor.position();
                    if (!abductor.hasEffect(MobEffects.INVISIBILITY)) {
                        for (Entity near : world.getEntitiesOfClass(Entity.class, new AABB(pos, pos).inflate(1.5), e -> e instanceof Player || e instanceof AbductorEntity)) {
                            if (near instanceof LivingEntity lv) {
                                lv.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false));
                            }
                            if (world instanceof ServerLevel sl) {
                                sl.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 15, 3.0, 3.0, 3.0, 0.1);
                            }
                        }
                    } else {
                        List<Player> victims = world.getEntitiesOfClass(Player.class, AABB.ofSize(pos, 2.5, 2.5, 2.5), Player::isAlive);
                        if (!victims.isEmpty()) {
                            abductor.discard();
                        }
                        int blessTicks = DeepVoidConfigConfiguration.VOIDBLESSINGTIMER.get().intValue();
                        for (Player victim : victims) {
                            if (victim instanceof ServerPlayer sp && !sp.level().dimension().equals(TDVBUGFIX_DEEP_VOID)) {
                                sp.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.VOID_BLESSING.get(), blessTicks, 0));
                                TdvBugFixHelper.safeChangeDimension(sp, TDVBUGFIX_DEEP_VOID, pos.x, 300.0, pos.z, true);
                            }
                        }
                    }
                });
            }

            int stare = abductor.getEntityData().get(AbductorEntity.DATA_stare);
            if (stare >= 40) {
                abductor.getEntityData().set(AbductorEntity.DATA_stare, 0);
                List<Player> nearPlayers = world.getEntitiesOfClass(Player.class, AABB.ofSize(center, 8.0, 8.0, 8.0), Player::isAlive);
                if (!nearPlayers.isEmpty()) {
                    nearPlayers.sort(Comparator.comparingDouble(p -> p.distanceToSqr(x, y, z)));
                    Player nearest = nearPlayers.get(0);
                    if (!nearest.hasEffect(TheDeepVoidModMobEffects.FIXATION.get()) && !nearest.isCreative() && !nearest.isSpectator()) {
                        if (world instanceof Level level) {
                            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("block.sculk_shrieker.shriek"));
                            if (sound != null) {
                                level.playSound(null, BlockPos.containing(abductor.getX(), abductor.getY(), abductor.getZ()), sound, SoundSource.HOSTILE, 1.4F, 0.2F);
                            }
                        }
                        nearest.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
                        nearest.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 3));
                        nearest.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 140, 0));
                        nearest.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.FIXATION.get(), 140, 0));
                    }
                }
            } else {
                abductor.getEntityData().set(AbductorEntity.DATA_stare, stare + 1);
            }
        }
    }

    @Mixin(IfPlayerFallsInVoidProcedure.class)
    public static abstract class IfPlayerFallsInVoidMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;DDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVoidFallTransfer(@Nullable Event event, double x, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof ServerPlayer sp) || sp.level().isClientSide() || !sp.isAlive()) {
                return;
            }

            ResourceKey<Level> currentDim = sp.level().dimension();
            double threshold = DeepVoidConfigConfiguration.TELEPORTHEIGHT.get();
            boolean fromEnd = currentDim.equals(Level.END);

            boolean shouldTransferToVoid = false;
            if (DeepVoidConfigConfiguration.PLAYERSTELEPORTINVOID.get()) {
                if (DeepVoidConfigConfiguration.ALLOWOTHERWORLDTP.get()) {
                    if (sp.getY() < threshold && !currentDim.equals(TDVBUGFIX_DEEP_VOID)) {
                        shouldTransferToVoid = true;
                    }
                } else if ((currentDim.equals(Level.OVERWORLD) || currentDim.equals(Level.NETHER)) && sp.getY() < threshold) {
                    shouldTransferToVoid = true;
                }
            }

            boolean endFallback = fromEnd && sp.getY() <= threshold && DeepVoidConfigConfiguration.PLAYERSTELEPORTINEND.get();
            if (shouldTransferToVoid || endFallback) {
                sp.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                    v.naturalTeleport = true;
                    v.syncPlayerVariables(sp);
                });
                TdvBugFixHelper.safeChangeDimension(sp, TDVBUGFIX_DEEP_VOID, sp.getX(), sp.getY(), sp.getZ(), true);
                // 切维前已记录 fromEnd，确保 ALLOWOTHERWORLDTP 开启时不再吞掉末地落虚空进度
                if (endFallback) {
                    TdvBugFixHelper.grantAdvancementSafely(sp, new ResourceLocation("the_deep_void:at_least_im_not_dead"));
                }
                return;
            }

            if (DeepVoidConfigConfiguration.DEEPVOIDTP.get() && sp.getY() < -70.0 && currentDim.equals(TDVBUGFIX_DEEP_VOID)) {
                sp.teleportTo(x, 300.0, z);
                sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), sp.getXRot());
                sp.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.VOID_BLESSING.get(), 280, 0, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            }
        }
    }

    @Mixin(PlayerJoinsWorldProcedure.class)
    public static abstract class PlayerJoinsWorldMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixPlayerJoinsWorld(@Nullable Event event, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
                return;
            }

            if (DeepVoidConfigConfiguration.ENDLESSABYSS.get()) {
                boolean alreadyTransferred = living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                        .orElse(new TheDeepVoidModVariables.PlayerVariables()).teleportToVoid;
                if (!alreadyTransferred) {
                    living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                        v.teleportToVoid = true;
                        v.naturalTeleport = true;
                        v.syncPlayerVariables(living);
                    });
                    living.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.VOID_BLESSING.get(), 600, 0));
                    if (living instanceof ServerPlayer sp && !sp.level().dimension().equals(TDVBUGFIX_DEEP_VOID)) {
                        TdvBugFixHelper.safeChangeDimension(sp, TDVBUGFIX_DEEP_VOID, sp.getX(), sp.getY(), sp.getZ(), true);
                    }
                }
            }

            var debilitated = TdvBugFixHelper.legacyDebilitated();
            if (debilitated != null && living.hasEffect(debilitated)) {
                living.removeEffect(debilitated);
                living.addEffect(new MobEffectInstance(debilitated, Integer.MAX_VALUE, 0, true, true));
            }
        }
    }

    @Mixin(PlayerRespawnsProcedure.class)
    public static abstract class PlayerRespawnsMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixPlayerRespawns(@Nullable Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof ServerPlayer sp)) {
                return;
            }

            if (DeepVoidConfigConfiguration.PURGATORY.get()) {
                sp.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.VOID_BLESSING.get(), 600, 0, false, false));
                if (!sp.level().dimension().equals(TDVBUGFIX_DEEP_VOID)) {
                    TdvBugFixHelper.safeChangeDimension(sp, TDVBUGFIX_DEEP_VOID, sp.getX(), 250.0, sp.getZ(), true);
                }
                TheDeepVoidMod.queueServerWork(5, () -> {
                    if (!sp.isAlive() || sp.hasDisconnected()) {
                        return;
                    }
                    sp.teleportTo(sp.getX(), 250.0, sp.getZ());
                    sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), sp.getXRot());
                    sp.connection.send(new ClientboundStopSoundPacket(new ResourceLocation("minecraft:block.portal.travel"), SoundSource.AMBIENT));
                    SoundEvent wind = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:wind_falling"));
                    if (wind != null) {
                        sp.level().playSound(null, sp.blockPosition(), wind, SoundSource.PLAYERS, 10.0F, 1.0F);
                    }
                    sp.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                        v.FallSound = true;
                        v.syncPlayerVariables(sp);
                    });
                    if (DeepVoidConfigConfiguration.GIVETORCHES.get()) {
                        ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Blocks.TORCH, 2));
                    }
                });
            }

            double parasitizedType = sp.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                    .orElse(new TheDeepVoidModVariables.PlayerVariables()).parasitizedType;
            String myName = sp.getDisplayName().getString();
            ResourceKey<net.minecraft.world.damagesource.DamageType> parasiteKey = ResourceKey.create(
                    Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:parasite"));
            float burstDamage = DeepVoidConfigConfiguration.FLESHPARASITETP.get().floatValue();

            if (parasitizedType == 1.0) {
                for (Player candidate : new ArrayList<>(world.players())) {
                    if (candidate.hasEffect(TheDeepVoidModMobEffects.PARASITIZED.get())
                            && candidate.getPersistentData().getString("parasitizedParasite").equals(myName)) {
                        tdvbugfix$triggerParasiteBurst(world, sp, candidate, parasiteKey, burstDamage);
                    }
                }
            } else if (DeepVoidConfigConfiguration.FLESHPARASITEENABLEENTITY.get() && world instanceof ServerLevel serverLevel) {
                // 使用维度已加载实体迭代器替代 2000³ 巨大 AABB 区块扫描
                List<LivingEntity> hosts = new ArrayList<>();
                for (Entity loaded : serverLevel.getAllEntities()) {
                    if (loaded instanceof LivingEntity lv
                            && lv.isAlive()
                            && lv.hasEffect(TheDeepVoidModMobEffects.PARASITIZED.get())
                            && lv.getPersistentData().getString("parasitizedParasite").equals(myName)) {
                        hosts.add(lv);
                    }
                }
                hosts.sort(Comparator.comparingDouble(e -> e.distanceToSqr(sp)));
                for (LivingEntity host : hosts) {
                    tdvbugfix$triggerParasiteBurst(serverLevel, sp, host, parasiteKey, burstDamage);
                }
            }
        }

        @Unique
        private static void tdvbugfix$triggerParasiteBurst(
                LevelAccessor world,
                ServerPlayer parasite,
                LivingEntity host,
                ResourceKey<net.minecraft.world.damagesource.DamageType> parasiteKey,
                float damage) {
            parasite.teleportTo(host.getX(), host.getY(), host.getZ());
            parasite.connection.teleport(parasite.getX(), parasite.getY(), parasite.getZ(), parasite.getYRot(), parasite.getXRot());
            host.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(parasiteKey), parasite), damage);
            host.removeEffect(TheDeepVoidModMobEffects.PARASITIZED.get());
            host.getPersistentData().putString("parasitizedParasite", "");
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:fleshy_explosion"));
                if (sound != null) {
                    level.playSound(null, BlockPos.containing(host.getX(), host.getY(), host.getZ()), sound, SoundSource.HOSTILE, 1.0F, 1.0F);
                }
            }
        }
    }

    @Pseudo
    @Mixin(ReturnPortalEntityCollidesInTheBlockProcedure.class)
    public static abstract class ReturnPortalCollideMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));
        @Unique
        private static final String TDVBUGFIX_PORTAL_CD = "tdvbugfix_return_portal_tick";

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixReturnPortalCollide(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof ServerPlayer sp) || !sp.isAlive()) {
                return;
            }
            if (sp.level().dimension().equals(TDVBUGFIX_DEEP_VOID)) {
                return;
            }
            long now = sp.level().getGameTime();
            long last = sp.getPersistentData().getLong(TDVBUGFIX_PORTAL_CD);
            // 防止实体持续停留在传送门方块内导致每 tick 重复排队与反复强传
            if (now - last < 20L) {
                return;
            }
            sp.getPersistentData().putLong(TDVBUGFIX_PORTAL_CD, now);

            sp.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.VOID_BLESSING.get(), 600, 0, true, true));
            if (TdvBugFixHelper.safeChangeDimension(sp, TDVBUGFIX_DEEP_VOID, 0.5, 300.0, 0.5, true)) {
                sp.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                    v.FallSound = true;
                    v.syncPlayerVariables(sp);
                });
                sp.connection.send(new ClientboundStopSoundPacket(new ResourceLocation("minecraft:block.portal.travel"), SoundSource.AMBIENT));
                SoundEvent wind = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:wind_falling"));
                if (wind != null) {
                    sp.level().playSound(null, sp.blockPosition(), wind, SoundSource.PLAYERS, 10.0F, 1.0F);
                }
            }
        }
    }

    @Mixin(VoidMirrorRightclickedProcedure.class)
    public static abstract class VoidMirrorRightclickedMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVoidMirror(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof LivingEntity user)) {
                return;
            }
            if (user instanceof Player p) {
                p.getCooldowns().addCooldown(itemstack.getItem(), 100);
            }
            tdvbugfix$playSound(world, user, "block.respawn_anchor.set_spawn", 1.0F, 0.5F);
            user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4, false, false));

            int[] chargeTicks = {5, 10, 15};
            for (int tick : chargeTicks) {
                TheDeepVoidMod.queueServerWork(tick, () -> {
                    if (!user.isAlive()) {
                        return;
                    }
                    if (!tdvbugfix$isHolding(user, itemstack)) {
                        if (tick == 5) {
                            tdvbugfix$playSound(world, user, "block.respawn_anchor.deplete", 1.0F, 0.9F);
                        }
                        user.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    } else {
                        tdvbugfix$playSound(world, user, "particle.soul_escape", 1.0F, 0.8F);
                        tdvbugfix$playSound(world, user, "particle.soul_escape", 1.0F, 0.9F);
                        tdvbugfix$playSound(world, user, "particle.soul_escape", 1.0F, 1.0F);
                    }
                });
            }

            TheDeepVoidMod.queueServerWork(100, () -> {
                if (!user.isAlive()) {
                    return;
                }
                if (!tdvbugfix$isHolding(user, itemstack)) {
                    tdvbugfix$playSound(world, user, "block.respawn_anchor.deplete", 1.0F, 0.9F);
                    user.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    return;
                }
                tdvbugfix$playSound(world, user, "the_deep_void:abductor_ambient", 2.0F, 0.9F);
                user.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
                if (user.level().dimension().equals(TDVBUGFIX_DEEP_VOID)) {
                    user.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.VOID_BLESSING.get(), 400, 0, false, false));
                    TdvBugFixHelper.safeChangeDimension(user, Level.OVERWORLD, user.getX(), 300.0, user.getZ(), true);
                } else {
                    user.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                        v.naturalTeleport = true;
                        v.syncPlayerVariables(user);
                    });
                    TdvBugFixHelper.safeChangeDimension(user, TDVBUGFIX_DEEP_VOID, user.getX(), user.getY(), user.getZ(), true);
                }
            });
        }

        @Unique
        private static boolean tdvbugfix$isHolding(LivingEntity user, ItemStack stack) {
            return user.getMainHandItem().is(stack.getItem()) || user.getOffhandItem().is(stack.getItem());
        }

        @Unique
        private static void tdvbugfix$playSound(LevelAccessor world, Entity entity, String id, float vol, float pitch) {
            if (world instanceof Level level && !level.isClientSide()) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), sound, SoundSource.PLAYERS, vol, pitch);
                }
            }
        }
    }

    @Mixin(VoidPendantPlayerFinishesUsingItemProcedure.class)
    public static abstract class VoidPendantFinishUsingMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVoidPendant(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof LivingEntity user)) {
                return;
            }

            var tag = itemstack.getOrCreateTag();
            if (!tag.getBoolean("linked")) {
                if (!user.level().dimension().equals(TDVBUGFIX_DEEP_VOID)) {
                    return;
                }
                if (user instanceof Player p) {
                    p.getCooldowns().addCooldown(itemstack.getItem(), 300);
                }
                user.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 180, 0));
                user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 42, 4, false, false));
                tdvbugfix$playSound(world, user, "block.respawn_anchor.set_spawn", 0.5F);

                TheDeepVoidMod.queueServerWork(42, () -> {
                    if (!user.isAlive()) {
                        return;
                    }
                    if (!tdvbugfix$isHolding(user, itemstack)) {
                        tdvbugfix$playSound(world, user, "block.respawn_anchor.deplete", 1.0F);
                        return;
                    }
                    // 仅叠加一次 +250 高度并直接安全切维，彻底消除 +500 双倍偏移与 WIN_GAME 终末之诗
                    double targetY = user.getY() + 250.0;
                    user.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.VOID_BLESSING.get(), 420, 0));
                    TdvBugFixHelper.safeChangeDimension(user, Level.OVERWORLD, user.getX(), targetY, user.getZ(), true);
                    if (user instanceof ServerPlayer sp) {
                        TdvBugFixHelper.grantAdvancementSafely(sp, new ResourceLocation("the_deep_void:not_my_cup_of_tea"));
                    }
                });
            } else {
                BlockPos corePos = BlockPos.containing(tag.getDouble("coreX"), tag.getDouble("coreY"), tag.getDouble("coreZ"));
                if (world.getBlockState(corePos).is(TheDeepVoidModBlocks.VOID_CORE.get())) {
                    if (user instanceof Player p) {
                        p.getCooldowns().addCooldown(itemstack.getItem(), 300);
                    }
                    user.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 180, 0));
                    user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 42, 4, false, false));
                    tdvbugfix$playSound(world, user, "block.respawn_anchor.set_spawn", 0.5F);

                    TheDeepVoidMod.queueServerWork(42, () -> {
                        if (!user.isAlive()) {
                            return;
                        }
                        if (!tdvbugfix$isHolding(user, itemstack)) {
                            tdvbugfix$playSound(world, user, "block.respawn_anchor.deplete", 1.0F);
                            return;
                        }
                        // 传送到 VOID_CORE 正上方中心，避免陷入实心方块内卡死窒息
                        double destX = corePos.getX() + 0.5;
                        double destY = corePos.getY() + 1.0;
                        double destZ = corePos.getZ() + 0.5;
                        user.teleportTo(destX, destY, destZ);
                        if (user instanceof ServerPlayer sp) {
                            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), sp.getXRot());
                        }
                    });
                } else if (user instanceof Player p) {
                    p.displayClientMessage(Component.translatable("item.the_deep_void.void_pendant.core"), false);
                }
            }
        }

        @Unique
        private static boolean tdvbugfix$isHolding(LivingEntity user, ItemStack stack) {
            return user.getMainHandItem().is(stack.getItem()) || user.getOffhandItem().is(stack.getItem());
        }

        @Unique
        private static void tdvbugfix$playSound(LevelAccessor world, Entity entity, String id, float pitch) {
            if (world instanceof Level level && !level.isClientSide()) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), sound, SoundSource.PLAYERS, 1.0F, pitch);
                }
            }
        }
    }
}
