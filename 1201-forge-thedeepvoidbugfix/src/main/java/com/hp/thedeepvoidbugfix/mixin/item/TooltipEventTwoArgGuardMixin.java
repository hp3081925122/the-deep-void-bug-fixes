package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.sombrius.thedeepvoid.procedures.ApostasyDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.BlackHoleDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.BloodyRibCageArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.DoubleBarrelShotgunDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.EldritchMawDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.FlyWingsDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.HeresyDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.IchorStriderDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.MisanthropyDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.PerilDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.SoulWingsArmorDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.VehemenceDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.VoidCloakDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.VoidriumBulwarkDescriptionProcedure;
import net.sombrius.thedeepvoid.procedures.WeaverArmorDescriptionProcedure;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 MCR-03：拦截全部 15 个类注解缺失 Dist.CLIENT 且内部引用 Screen 的二参 ItemTooltipEvent 过程类，
 * 避免在物理专用服务端被直接或间接调用 execute 时触发客户端类加载崩溃。
 */
@Mixin(value = {
        ApostasyDescriptionProcedure.class,
        BlackHoleDescriptionProcedure.class,
        BloodyRibCageArmorDescriptionProcedure.class,
        DoubleBarrelShotgunDescriptionProcedure.class,
        EldritchMawDescriptionProcedure.class,
        FlyWingsDescriptionProcedure.class,
        HeresyDescriptionProcedure.class,
        IchorStriderDescriptionProcedure.class,
        MisanthropyDescriptionProcedure.class,
        PerilDescriptionProcedure.class,
        SoulWingsArmorDescriptionProcedure.class,
        VehemenceDescriptionProcedure.class,
        VoidCloakDescriptionProcedure.class,
        VoidriumBulwarkDescriptionProcedure.class,
        WeaverArmorDescriptionProcedure.class
}, remap = false)
public abstract class TooltipEventTwoArgGuardMixin {

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$guardNonClient(
            @Nullable Event event,
            ItemStack itemstack,
            List<Component> tooltip,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isDedicatedServerFixesEnabled() && FMLEnvironment.dist != Dist.CLIENT) {
            ci.cancel();
        }
    }
}
