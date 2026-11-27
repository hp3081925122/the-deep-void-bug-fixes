package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.sombrius.thedeepvoid.init.ArmorAnimationFactory;
import net.sombrius.thedeepvoid.item.FlyWingsFlyItem;
import net.sombrius.thedeepvoid.item.FlyWingsItem;
import net.sombrius.thedeepvoid.item.SoulWingsFlyItem;
import net.sombrius.thedeepvoid.item.SoulWingsItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ArmorAnimationFactory 无差别清空第三方模组 GeoItem 盔甲 geckoAnim 与 getOrCreateTag() 污染（MCR-38/MCR-22）。
 */
@Mixin(ArmorAnimationFactory.class)
public abstract class ArmorAnimationFactoryMixin {

    @Unique
    private static final EquipmentSlot[] TDV_ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    @Unique
    private static final String TDV_KEY_ANIM = "geckoAnim";

    @Unique
    private static final String TDV_KEY_CLEAR_TICK = "tdvbugfix_armor_anim_clear_tick";

    @Inject(method = "animatedArmors", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeArmorAnimations(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (event == null || event.phase != TickEvent.Phase.END || event.player == null) {
            return;
        }

        Player player = event.player;
        for (EquipmentSlot slot : TDV_ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.hasTag()) {
                continue;
            }
            // 先严格校验是否为本模组 4 种翅膀盔甲，绝不触碰或清空其他模组 Geo 盔甲的 NBT
            Item item = stack.getItem();
            if (!tdvbugfix$isModWingsArmor(item)) {
                continue;
            }
            CompoundTag tag = stack.getTag();
            if (tag == null) {
                continue;
            }
            String anim = tag.getString(TDV_KEY_ANIM);
            if (anim.isEmpty()) {
                if (!player.level().isClientSide() && tag.contains(TDV_KEY_CLEAR_TICK)) {
                    tag.remove(TDV_KEY_CLEAR_TICK);
                }
                continue;
            }

            if (player.level().isClientSide()) {
                tdvbugfix$setArmorAnimation(item, anim);
                tag.putString(TDV_KEY_ANIM, "");
            } else {
                int now = player.tickCount;
                if (!tag.contains(TDV_KEY_CLEAR_TICK)) {
                    tag.putInt(TDV_KEY_CLEAR_TICK, now);
                } else if (now - tag.getInt(TDV_KEY_CLEAR_TICK) >= 2) {
                    tag.putString(TDV_KEY_ANIM, "");
                    tag.remove(TDV_KEY_CLEAR_TICK);
                }
            }
        }
    }

    @Unique
    private static boolean tdvbugfix$isModWingsArmor(Item item) {
        return item instanceof SoulWingsItem
                || item instanceof SoulWingsFlyItem
                || item instanceof FlyWingsItem
                || item instanceof FlyWingsFlyItem;
    }

    @Unique
    private static void tdvbugfix$setArmorAnimation(Item item, String anim) {
        if (item instanceof SoulWingsItem soulWings) {
            soulWings.animationprocedure = anim;
        } else if (item instanceof SoulWingsFlyItem soulWingsFly) {
            soulWingsFly.animationprocedure = anim;
        } else if (item instanceof FlyWingsItem flyWings) {
            flyWings.animationprocedure = anim;
        } else if (item instanceof FlyWingsFlyItem flyWingsFly) {
            flyWingsFly.animationprocedure = anim;
        }
    }
}
