package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.sombrius.thedeepvoid.procedures.AllSeeingArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.BismuthNetheriteArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.BloodstoneArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.CrawlerArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.CultArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.DarkSteelChainmailDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.FleshArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.GildedArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.GunslingerArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.HunterArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.LavenditeArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.OnyxArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.PlagueDoctorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.RottenBoneArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.SentientArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.VoidriumArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.VultureArmorDescriptionProcedure;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 MCR-03：拦截全部 17 个类注解缺失 Dist.CLIENT 且内部引用 Screen 的三参 ItemTooltipEvent 过程类
 * （含 RottenBoneArmorDescriptionProcedure、SentientArmorDescriptionProcedure 等），
 * 避免在物理专用服务端被直接或间接调用 execute 时触发客户端类加载崩溃。
 */
@Mixin(value = {
        AllSeeingArmorDescriptionProcedure.class,
        BismuthNetheriteArmorDescriptionProcedure.class,
        BloodstoneArmorDescriptionProcedure.class,
        CrawlerArmorDescriptionProcedure.class,
        CultArmorDescriptionProcedure.class,
        DarkSteelChainmailDescriptionProcedure.class,
        FleshArmorDescriptionProcedure.class,
        GildedArmorDescriptionProcedure.class,
        GunslingerArmorDescriptionProcedure.class,
        HunterArmorDescriptionProcedure.class,
        LavenditeArmorDescriptionProcedure.class,
        OnyxArmorDescriptionProcedure.class,
        PlagueDoctorDescriptionProcedure.class,
        RottenBoneArmorDescriptionProcedure.class,
        SentientArmorDescriptionProcedure.class,
        VoidriumArmorDescriptionProcedure.class,
        VultureArmorDescriptionProcedure.class
}, remap = false)
public abstract class TooltipEventThreeArgGuardMixin {

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$guardNonClient(
            @Nullable Event event,
            Entity entity,
            ItemStack itemstack,
            List<Component> tooltip,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isDedicatedServerFixesEnabled() && FMLEnvironment.dist != Dist.CLIENT) {
            ci.cancel();
        }
    }
}
