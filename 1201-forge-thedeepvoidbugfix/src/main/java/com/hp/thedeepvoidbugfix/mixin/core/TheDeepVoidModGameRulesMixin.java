package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Map;

/**
 * 修复 MCR-02：对原版 GameRules.register 写入 GAME_RULE_TYPES 加同步锁，
 * 防止 TheDeepVoidModGameRules 等模组在静态初始化并发注册游戏规则时损坏 TreeMap。
 */
@Mixin(GameRules.class)
public abstract class TheDeepVoidModGameRulesMixin {

    @Redirect(
            method = "register",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
    )
    private static Object tdvbugfix$synchronizedGameRuleRegisterPut(Map<Object, Object> map, Object key, Object value) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return map.put(key, value);
        }
        synchronized (map) {
            return map.put(key, value);
        }
    }
}
