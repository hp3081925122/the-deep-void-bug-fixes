package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.item.GarumItem;
import net.sombrius.thedeepvoid.item.GrimberryPieItem;
import net.sombrius.thedeepvoid.item.KnightfishItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-23 食物与消耗品缺陷：
 * 1. KnightfishItem：移除致命的 nutrition(-99)/saturationMod(-99.0F)（原版 FoodData.eat 会扣出 -79 负饥饿值），
 *    改为安全 0 值并在食用完成时将玩家饱食度与饱和度钳位清空至 0，忠实保留原负面恶搞意图且杜绝负饥饿值坏态；
 * 2. GrimberryPieItem：受配置 fixGrimberryPieSaturation 控制，将误填的 saturationMod 10.0F（160 饱和度）修正为 1.0F；
 * 3. GarumItem：补齐 alwaysEat，使玩家在满饥饿值时也可正常饮用触发其满血增益/残血负效逻辑。
 */
@Mixin(Item.class)
public abstract class FoodAndConsumableFixesMixin {

    @Unique
    private static final FoodProperties TDVBUGFIX_KNIGHTFISH_FOOD =
            new FoodProperties.Builder().nutrition(0).saturationMod(0.0F).alwaysEat().build();

    @Unique
    private static final FoodProperties TDVBUGFIX_GRIMBERRY_PIE_FOOD =
            new FoodProperties.Builder().nutrition(8).saturationMod(1.0F).build();

    @Unique
    private static final FoodProperties TDVBUGFIX_GARUM_FOOD =
            new FoodProperties.Builder().nutrition(0).saturationMod(0.0F).alwaysEat().build();

    @Inject(method = "getFoodProperties", at = @At("RETURN"), cancellable = true)
    private void tdvbugfix$fixAbnormalFoodProperties(CallbackInfoReturnable<FoodProperties> cir) {
        Object self = this;
        if (self instanceof KnightfishItem) {
            if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                cir.setReturnValue(TDVBUGFIX_KNIGHTFISH_FOOD);
            }
        } else if (self instanceof GrimberryPieItem) {
            if (TdvBugFixConfig.isGrimberryPieSaturationFixEnabled()) {
                cir.setReturnValue(TDVBUGFIX_GRIMBERRY_PIE_FOOD);
            }
        } else if (self instanceof GarumItem) {
            if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                cir.setReturnValue(TDVBUGFIX_GARUM_FOOD);
            }
        }
    }

    @Inject(method = "finishUsingItem", at = @At("RETURN"))
    private void tdvbugfix$applySafeKnightfishHungerDrain(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            CallbackInfoReturnable<ItemStack> cir) {
        if ((Object) this instanceof KnightfishItem
                && TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()
                && !level.isClientSide()
                && entity instanceof Player player) {
            // 安全清空饱食度与饱和度并钳位下限为 0，替代原版导致 -79 负饥饿值的缺陷
            player.getFoodData().setFoodLevel(0);
            player.getFoodData().setSaturation(0.0F);
        }
    }
}
