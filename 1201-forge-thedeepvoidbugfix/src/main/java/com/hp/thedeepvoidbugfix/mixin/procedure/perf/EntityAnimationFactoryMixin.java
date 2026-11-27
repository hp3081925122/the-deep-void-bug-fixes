package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.sombrius.thedeepvoid.init.EntityAnimationFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoEntity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 优化 EntityAnimationFactory#onEntityTick：前置 GeoEntity 门控取代全服每生物 110 次 instanceof，
 * 并避免服务端同 tick 清空 SynchedEntityData 吞掉客户端动画（MCR-38）。
 */
@Mixin(EntityAnimationFactory.class)
public abstract class EntityAnimationFactoryMixin {

    @Unique
    private static final String TDV_ENTITY_PREFIX = "net.sombrius.thedeepvoid.entity.";

    @Unique
    private static final MethodHandle[] TDV_NO_HANDLE = new MethodHandle[0];

    @Unique
    private static final ConcurrentHashMap<Class<?>, MethodHandle[]> TDV_HANDLE_CACHE = new ConcurrentHashMap<>();

    /** 记录服务端实体上次观测到的非空同步动画名与首次观测 tick，延迟 2 tick 归位防止吞动画 */
    @Unique
    private static final Map<LivingEntity, String> TDV_SERVER_LAST_ANIM = Collections.synchronizedMap(new WeakHashMap<>());

    @Unique
    private static final Map<LivingEntity, Integer> TDV_SERVER_FIRST_TICK = Collections.synchronizedMap(new WeakHashMap<>());

    @Inject(method = "onEntityTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeEntityAnimTick(LivingEvent.LivingTickEvent event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (event == null) {
            return;
        }
        LivingEntity entity = event.getEntity();
        // 首行快速过滤全服 99% 的原版与第三方非 GeoEntity 生物
        if (!(entity instanceof GeoEntity)) {
            return;
        }
        Class<?> clazz = entity.getClass();
        if (!clazz.getName().startsWith(TDV_ENTITY_PREFIX)) {
            return;
        }

        MethodHandle[] handles = TDV_HANDLE_CACHE.computeIfAbsent(clazz, EntityAnimationFactoryMixin::tdvbugfix$resolveHandles);
        if (handles.length != 3) {
            return;
        }

        try {
            String synced = (String) handles[0].invoke(entity);
            if (synced == null || "undefined".equals(synced)) {
                if (!entity.level().isClientSide()) {
                    TDV_SERVER_LAST_ANIM.remove(entity);
                    TDV_SERVER_FIRST_TICK.remove(entity);
                }
                return;
            }

            if (entity.level().isClientSide()) {
                // 客户端侧直接消费动画并重置本地同步值，防止同动画反复重放
                handles[1].invoke(entity, "undefined");
                handles[2].invoke(entity, synced);
            } else {
                // 服务端侧保留至少 2 个 tick 供 ServerEntity#sendChanges 发送后再归位，彻底修复联机吞动画
                int nowTick = entity.tickCount;
                String prevAnim = TDV_SERVER_LAST_ANIM.get(entity);
                Integer firstTick = TDV_SERVER_FIRST_TICK.get(entity);
                if (firstTick == null || !synced.equals(prevAnim)) {
                    TDV_SERVER_LAST_ANIM.put(entity, synced);
                    TDV_SERVER_FIRST_TICK.put(entity, nowTick);
                } else if (nowTick - firstTick >= 2) {
                    handles[1].invoke(entity, "undefined");
                    handles[2].invoke(entity, synced);
                    TDV_SERVER_LAST_ANIM.remove(entity);
                    TDV_SERVER_FIRST_TICK.remove(entity);
                }
            }
        } catch (Throwable ignored) {
            // 防御异常保护实体主循环
        }
    }

    @Unique
    private static MethodHandle[] tdvbugfix$resolveHandles(Class<?> clazz) {
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle getSynced = lookup.findVirtual(clazz, "getSyncedAnimation", MethodType.methodType(String.class));
            MethodHandle setAnim = lookup.findVirtual(clazz, "setAnimation", MethodType.methodType(void.class, String.class));
            MethodHandle setProc = lookup.findSetter(clazz, "animationprocedure", String.class);
            return new MethodHandle[]{getSynced, setAnim, setProc};
        } catch (Throwable t) {
            return TDV_NO_HANDLE;
        }
    }
}
