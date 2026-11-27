package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.sombrius.thedeepvoid.item.AdaptiveClawItem;
import net.sombrius.thedeepvoid.item.AllSeeingSwordItem;
import net.sombrius.thedeepvoid.item.AnimosityHiddenItem;
import net.sombrius.thedeepvoid.item.AnimosityItem;
import net.sombrius.thedeepvoid.item.BallAndChainItem;
import net.sombrius.thedeepvoid.item.BismuthNetheriteAxeItem;
import net.sombrius.thedeepvoid.item.BismuthNetheriteShovelItem;
import net.sombrius.thedeepvoid.item.BismuthNetheriteSwordItem;
import net.sombrius.thedeepvoid.item.BloodBowItem;
import net.sombrius.thedeepvoid.item.BloodthirstyClawsItem;
import net.sombrius.thedeepvoid.item.BloodyChainsawItem;
import net.sombrius.thedeepvoid.item.BoneCrawlerClawItem;
import net.sombrius.thedeepvoid.item.BoneScytheItem;
import net.sombrius.thedeepvoid.item.CeremonialDaggerItem;
import net.sombrius.thedeepvoid.item.ChainGauntletItem;
import net.sombrius.thedeepvoid.item.ClawScytheItem;
import net.sombrius.thedeepvoid.item.CruelStilettoItem;
import net.sombrius.thedeepvoid.item.DevourerShieldItem;
import net.sombrius.thedeepvoid.item.EyeShieldItem;
import net.sombrius.thedeepvoid.item.FleshGloveItem;
import net.sombrius.thedeepvoid.item.ForbiddenTomeItem;
import net.sombrius.thedeepvoid.item.GooSwordItem;
import net.sombrius.thedeepvoid.item.GrimScytheItem;
import net.sombrius.thedeepvoid.item.GrimSickleItem;
import net.sombrius.thedeepvoid.item.HammerAndChiselItem;
import net.sombrius.thedeepvoid.item.HardFleshSwordItem;
import net.sombrius.thedeepvoid.item.HunterClawsItem;
import net.sombrius.thedeepvoid.item.IchorGreatswordItem;
import net.sombrius.thedeepvoid.item.JudgementItem;
import net.sombrius.thedeepvoid.item.KnivesGloveItem;
import net.sombrius.thedeepvoid.item.LavenditeShieldItem;
import net.sombrius.thedeepvoid.item.LavenditeSwordItem;
import net.sombrius.thedeepvoid.item.LivingScytheItem;
import net.sombrius.thedeepvoid.item.NecronomiconItem;
import net.sombrius.thedeepvoid.item.NervesOfSteelItem;
import net.sombrius.thedeepvoid.item.OffHandVoidDaggerItem;
import net.sombrius.thedeepvoid.item.OnyxScytheItem;
import net.sombrius.thedeepvoid.item.PlagueDoctorGloveItem;
import net.sombrius.thedeepvoid.item.PlaguebringerItem;
import net.sombrius.thedeepvoid.item.PullFromBelowItem;
import net.sombrius.thedeepvoid.item.ReapingHookItem;
import net.sombrius.thedeepvoid.item.RootingTomeItem;
import net.sombrius.thedeepvoid.item.RotTongueItem;
import net.sombrius.thedeepvoid.item.RustyClawsItem;
import net.sombrius.thedeepvoid.item.ShadestormItem;
import net.sombrius.thedeepvoid.item.SharpshooterItem;
import net.sombrius.thedeepvoid.item.SoulCleaverItem;
import net.sombrius.thedeepvoid.item.StingerItem;
import net.sombrius.thedeepvoid.item.TheCatcherItem;
import net.sombrius.thedeepvoid.item.TheHarvestItem;
import net.sombrius.thedeepvoid.item.TombstoneItem;
import net.sombrius.thedeepvoid.item.VoidDaggerItem;
import net.sombrius.thedeepvoid.item.VoidMatterGreatswordItem;
import net.sombrius.thedeepvoid.item.VoidMatterScytheItem;
import net.sombrius.thedeepvoid.item.VoidSickleItem;
import net.sombrius.thedeepvoid.item.VoidriumSwordItem;
import net.sombrius.thedeepvoid.item.VoodooDollItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 MCR-03：拦截全部 57 个在 appendHoverText 中直接调用 Screen.hasShiftDown() 过程的物品类，
 * 在非客户端环境（物理专用服务端）提前返回，彻底防止触发 NoClassDefFoundError 崩服。
 */
@Mixin({
        AdaptiveClawItem.class,
        AllSeeingSwordItem.class,
        AnimosityHiddenItem.class,
        AnimosityItem.class,
        BallAndChainItem.class,
        BismuthNetheriteAxeItem.class,
        BismuthNetheriteShovelItem.class,
        BismuthNetheriteSwordItem.class,
        BloodBowItem.class,
        BloodthirstyClawsItem.class,
        BloodyChainsawItem.class,
        BoneCrawlerClawItem.class,
        BoneScytheItem.class,
        CeremonialDaggerItem.class,
        ChainGauntletItem.class,
        ClawScytheItem.class,
        CruelStilettoItem.class,
        DevourerShieldItem.class,
        EyeShieldItem.class,
        FleshGloveItem.class,
        ForbiddenTomeItem.class,
        GooSwordItem.class,
        GrimScytheItem.class,
        GrimSickleItem.class,
        HammerAndChiselItem.class,
        HardFleshSwordItem.class,
        HunterClawsItem.class,
        IchorGreatswordItem.class,
        JudgementItem.class,
        KnivesGloveItem.class,
        LavenditeShieldItem.class,
        LavenditeSwordItem.class,
        LivingScytheItem.class,
        NecronomiconItem.class,
        NervesOfSteelItem.class,
        OffHandVoidDaggerItem.class,
        OnyxScytheItem.class,
        PlagueDoctorGloveItem.class,
        PlaguebringerItem.class,
        PullFromBelowItem.class,
        ReapingHookItem.class,
        RootingTomeItem.class,
        RotTongueItem.class,
        RustyClawsItem.class,
        ShadestormItem.class,
        SharpshooterItem.class,
        SoulCleaverItem.class,
        StingerItem.class,
        TheCatcherItem.class,
        TheHarvestItem.class,
        TombstoneItem.class,
        VoidDaggerItem.class,
        VoidMatterGreatswordItem.class,
        VoidMatterScytheItem.class,
        VoidSickleItem.class,
        VoidriumSwordItem.class,
        VoodooDollItem.class
})
public abstract class DedicatedServerTooltipGuardMixin {

    @Inject(method = "appendHoverText", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardDedicatedServerTooltip(
            ItemStack stack,
            Level level,
            List<Component> tooltip,
            TooltipFlag flag,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isDedicatedServerFixesEnabled() && FMLEnvironment.dist != Dist.CLIENT) {
            ci.cancel();
        }
    }
}
