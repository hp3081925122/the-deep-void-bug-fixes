package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 缓存 3 个 3D 盔甲类 4 个部件（HuntersItem.Helmet、PlagueDoctorItem.Helmet、
 * VultureItem.Helmet、VultureItem.Chestplate）的烘焙 HumanoidModel，
 * 消除每帧重复调用 bakeLayer（含 Vulture 胸甲单帧 3 次 bakeLayer）与大量 ModelPart/Map 堆分配（MCR-37）。
 */
@Mixin(targets = {
        "net.sombrius.thedeepvoid.item.HuntersItem$Helmet$1",
        "net.sombrius.thedeepvoid.item.PlagueDoctorItem$Helmet$1",
        "net.sombrius.thedeepvoid.item.VultureItem$Helmet$1",
        "net.sombrius.thedeepvoid.item.VultureItem$Chestplate$1"
})
public abstract class ArmorBakeLayerCacheMixin {

    @Unique
    private EntityModelSet tdvbugfix$cachedModelSet;

    @Unique
    private HumanoidModel<?> tdvbugfix$cachedArmorModel;

    @SuppressWarnings("rawtypes")
    @Inject(method = "getHumanoidArmorModel", at = @At("HEAD"), cancellable = true, remap = false)
    private void tdvbugfix$returnCachedArmorModel(
            LivingEntity livingEntity,
            ItemStack itemStack,
            EquipmentSlot equipmentSlot,
            HumanoidModel original,
            CallbackInfoReturnable<HumanoidModel> cir) {
        if (!TdvBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        EntityModelSet currentSet = Minecraft.getInstance().getEntityModels();
        if (this.tdvbugfix$cachedArmorModel != null && this.tdvbugfix$cachedModelSet == currentSet) {
            HumanoidModel<?> cached = this.tdvbugfix$cachedArmorModel;
            cached.crouching = livingEntity.isShiftKeyDown();
            cached.riding = original.riding;
            cached.young = livingEntity.isBaby();
            cir.setReturnValue(cached);
        }
    }

    @SuppressWarnings("rawtypes")
    @Inject(method = "getHumanoidArmorModel", at = @At("RETURN"), remap = false)
    private void tdvbugfix$storeBakedArmorModel(
            LivingEntity livingEntity,
            ItemStack itemStack,
            EquipmentSlot equipmentSlot,
            HumanoidModel original,
            CallbackInfoReturnable<HumanoidModel> cir) {
        if (!TdvBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        HumanoidModel<?> built = cir.getReturnValue();
        if (built != null && built != this.tdvbugfix$cachedArmorModel) {
            this.tdvbugfix$cachedModelSet = Minecraft.getInstance().getEntityModels();
            this.tdvbugfix$cachedArmorModel = built;
        }
    }
}
