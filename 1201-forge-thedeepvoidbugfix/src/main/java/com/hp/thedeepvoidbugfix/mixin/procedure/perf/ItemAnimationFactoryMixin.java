package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.sombrius.thedeepvoid.init.ItemAnimationFactory;
import net.sombrius.thedeepvoid.item.ApostasyItem;
import net.sombrius.thedeepvoid.item.DoubleBarrelShotgunItem;
import net.sombrius.thedeepvoid.item.EldritchMawItem;
import net.sombrius.thedeepvoid.item.HeresyItem;
import net.sombrius.thedeepvoid.item.MisanthropyItem;
import net.sombrius.thedeepvoid.item.PerilItem;
import net.sombrius.thedeepvoid.item.PerilOffHandItem;
import net.sombrius.thedeepvoid.item.VehemenceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ItemAnimationFactory 的全服每 tick 4 次无条件 ItemStack.copy()、getOrCreateTag() NBT 污染、
 * 服务端先行清零吞动画与专服直引 disableUseAnim 崩溃风险（MCR-38/MCR-03/MCR-22）。
 */
@Mixin(ItemAnimationFactory.class)
public abstract class ItemAnimationFactoryMixin {

    @Unique
    private static final String TDV_KEY_ANIM = "geckoAnim";

    @Unique
    private static final String TDV_KEY_CLEAR_TICK = "tdvbugfix_anim_clear_tick";

    @Inject(method = "disableUseAnim", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$guardDisableUseAnim(String hand, CallbackInfo ci) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            ci.cancel();
        }
    }

    @Inject(method = "animatedItems", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeItemAnimations(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (event == null || event.phase != TickEvent.Phase.START || event.player == null) {
            return;
        }

        Player player = event.player;
        tdvbugfix$processHandStack(player, player.getMainHandItem());
        tdvbugfix$processHandStack(player, player.getOffhandItem());
    }

    @Unique
    private static void tdvbugfix$processHandStack(Player player, ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) {
            return;
        }
        Item item = stack.getItem();
        if (!tdvbugfix$isModGeoItem(item)) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        String anim = tag.getString(TDV_KEY_ANIM);
        if (anim.isEmpty()) {
            if (!player.level().isClientSide() && tag.contains(TDV_KEY_CLEAR_TICK)) {
                tag.remove(TDV_KEY_CLEAR_TICK);
            }
            return;
        }

        if (player.level().isClientSide()) {
            tdvbugfix$setItemAnimation(item, anim);
            tag.putString(TDV_KEY_ANIM, "");
        } else {
            // 服务端延迟 2 tick 再清空 NBT，确保容器槽位同步包先到达客户端后再复位
            int now = player.tickCount;
            if (!tag.contains(TDV_KEY_CLEAR_TICK)) {
                tag.putInt(TDV_KEY_CLEAR_TICK, now);
            } else if (now - tag.getInt(TDV_KEY_CLEAR_TICK) >= 2) {
                tag.putString(TDV_KEY_ANIM, "");
                tag.remove(TDV_KEY_CLEAR_TICK);
            }
        }
    }

    @Unique
    private static boolean tdvbugfix$isModGeoItem(Item item) {
        return item instanceof HeresyItem
                || item instanceof ApostasyItem
                || item instanceof MisanthropyItem
                || item instanceof EldritchMawItem
                || item instanceof PerilItem
                || item instanceof DoubleBarrelShotgunItem
                || item instanceof PerilOffHandItem
                || item instanceof VehemenceItem;
    }

    @Unique
    private static void tdvbugfix$setItemAnimation(Item item, String anim) {
        if (item instanceof HeresyItem heresy) {
            heresy.animationprocedure = anim;
        } else if (item instanceof ApostasyItem apostasy) {
            apostasy.animationprocedure = anim;
        } else if (item instanceof MisanthropyItem misanthropy) {
            misanthropy.animationprocedure = anim;
        } else if (item instanceof EldritchMawItem maw) {
            maw.animationprocedure = anim;
        } else if (item instanceof PerilItem peril) {
            peril.animationprocedure = anim;
        } else if (item instanceof DoubleBarrelShotgunItem shotgun) {
            shotgun.animationprocedure = anim;
        } else if (item instanceof PerilOffHandItem perilOff) {
            perilOff.animationprocedure = anim;
        } else if (item instanceof VehemenceItem vehemence) {
            vehemence.animationprocedure = anim;
        }
    }
}
