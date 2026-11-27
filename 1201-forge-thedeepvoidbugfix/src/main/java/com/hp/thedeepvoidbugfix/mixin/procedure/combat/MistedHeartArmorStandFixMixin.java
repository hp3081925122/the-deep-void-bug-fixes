package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.MistedHeartLivingEntityIsHitWithItemProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复迷雾之心（Misted Heart）击打盔甲架或玩家复制任意物品的刷物漏洞（GitHub #14）：
 * 1. 增加服务端守卫，禁止复制盔甲架与玩家身上的装备；
 * 2. 仅允许复制有耐久损耗意义的装备，并去除空 NBT 污染。
 */
@Mixin(MistedHeartLivingEntityIsHitWithItemProcedure.class)
public abstract class MistedHeartArmorStandFixMixin {

    @Unique
    private static final TagKey<Item> TDVBUGFIX_CANNOT_COPY = ItemTags.create(new ResourceLocation("the_deep_void:misted_heart_cannot_copy"));

    @Inject(
            method = "execute(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixMistedHeartCopy(Entity entity, Entity sourceentity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || sourceentity == null || sourceentity.level().isClientSide()) {
            return;
        }
        // 禁止对盔甲架与玩家触发装备复制
        if (entity instanceof ArmorStand || entity instanceof Player) {
            return;
        }
        if (!(entity instanceof LivingEntity target) || !(sourceentity instanceof LivingEntity attacker)) {
            return;
        }
        ItemStack held = attacker.getMainHandItem();
        if (!held.is(TheDeepVoidModItems.MISTED_HEART.get())) {
            return;
        }
        if (target.getHealth() > target.getMaxHealth() * 0.15F) {
            return;
        }
        if (attacker instanceof Player player && player.getCooldowns().getCooldownPercent(held.getItem(), 0.0F) > 0.0F) {
            return;
        }

        if (attacker instanceof Player player) {
            player.getCooldowns().addCooldown(TheDeepVoidModItems.MISTED_HEART.get(), 600);
        }

        int roll = Mth.nextInt(attacker.getRandom(), 1, 6);
        ItemStack candidate;
        if (roll == 1) {
            candidate = target.getMainHandItem();
        } else if (roll == 2) {
            candidate = target.getOffhandItem();
        } else if (roll == 3) {
            candidate = target.getItemBySlot(EquipmentSlot.FEET);
        } else if (roll == 4) {
            candidate = target.getItemBySlot(EquipmentSlot.LEGS);
        } else if (roll == 5) {
            candidate = target.getItemBySlot(EquipmentSlot.CHEST);
        } else {
            candidate = target.getItemBySlot(EquipmentSlot.HEAD);
        }

        if (candidate.isEmpty() || !candidate.isDamageableItem() || candidate.is(TDVBUGFIX_CANNOT_COPY)) {
            return;
        }

        ItemStack copied = candidate.copyWithCount(1);
        copied.setDamageValue(copied.getMaxDamage());
        attacker.setItemInHand(InteractionHand.MAIN_HAND, copied);
        if (attacker instanceof Player player) {
            player.getInventory().setChanged();
            player.getCooldowns().addCooldown(copied.getItem(), 1200);
        }
    }
}
