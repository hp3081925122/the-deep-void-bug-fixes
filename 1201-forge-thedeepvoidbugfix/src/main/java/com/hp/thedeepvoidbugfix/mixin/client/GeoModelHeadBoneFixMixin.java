package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.client.TdvClientRenderHelper;
import net.sombrius.thedeepvoid.entity.BigEyeEntity;
import net.sombrius.thedeepvoid.entity.CrossEyesEntity;
import net.sombrius.thedeepvoid.entity.DamnedEntity;
import net.sombrius.thedeepvoid.entity.FourEyesEntity;
import net.sombrius.thedeepvoid.entity.MultipleEyesEntity;
import net.sombrius.thedeepvoid.entity.RottenCorpseEntity;
import net.sombrius.thedeepvoid.entity.RottenCultMemberEntity;
import net.sombrius.thedeepvoid.entity.model.BigEyeModel;
import net.sombrius.thedeepvoid.entity.model.CrossEyesModel;
import net.sombrius.thedeepvoid.entity.model.DamnedModel;
import net.sombrius.thedeepvoid.entity.model.FourEyesModel;
import net.sombrius.thedeepvoid.entity.model.MultipleEyesModel;
import net.sombrius.thedeepvoid.entity.model.RottenCorpseModel;
import net.sombrius.thedeepvoid.entity.model.RottenCultMemberModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

/**
 * 修复 7 个 GeoModel 在 setCustomAnimations 中误查找小写 "head" 导致头部追踪彻底失效的问题（B5-P0）。
 * 对应 .geo.json 中的真实骨骼名全部为首字母大写 "Head"。
 */
public final class GeoModelHeadBoneFixMixin {

    private GeoModelHeadBoneFixMixin() {
    }

    @Mixin(value = BigEyeModel.class, remap = false)
    public static abstract class BigEyeModelMixin {
        @Inject(method = "setCustomAnimations", at = @At("HEAD"), cancellable = true, remap = false)
        private void tdvbugfix$fixHead(BigEyeEntity entity, long id, AnimationState<BigEyeEntity> state, CallbackInfo ci) {
            TdvClientRenderHelper.applyHeadRotation((GeoModel<?>) (Object) this, state, ci);
        }
    }

    @Mixin(value = CrossEyesModel.class, remap = false)
    public static abstract class CrossEyesModelMixin {
        @Inject(method = "setCustomAnimations", at = @At("HEAD"), cancellable = true, remap = false)
        private void tdvbugfix$fixHead(CrossEyesEntity entity, long id, AnimationState<CrossEyesEntity> state, CallbackInfo ci) {
            TdvClientRenderHelper.applyHeadRotation((GeoModel<?>) (Object) this, state, ci);
        }
    }

    @Mixin(value = DamnedModel.class, remap = false)
    public static abstract class DamnedModelMixin {
        @Inject(method = "setCustomAnimations", at = @At("HEAD"), cancellable = true, remap = false)
        private void tdvbugfix$fixHead(DamnedEntity entity, long id, AnimationState<DamnedEntity> state, CallbackInfo ci) {
            TdvClientRenderHelper.applyHeadRotation((GeoModel<?>) (Object) this, state, ci);
        }
    }

    @Mixin(value = FourEyesModel.class, remap = false)
    public static abstract class FourEyesModelMixin {
        @Inject(method = "setCustomAnimations", at = @At("HEAD"), cancellable = true, remap = false)
        private void tdvbugfix$fixHead(FourEyesEntity entity, long id, AnimationState<FourEyesEntity> state, CallbackInfo ci) {
            TdvClientRenderHelper.applyHeadRotation((GeoModel<?>) (Object) this, state, ci);
        }
    }

    @Mixin(value = MultipleEyesModel.class, remap = false)
    public static abstract class MultipleEyesModelMixin {
        @Inject(method = "setCustomAnimations", at = @At("HEAD"), cancellable = true, remap = false)
        private void tdvbugfix$fixHead(MultipleEyesEntity entity, long id, AnimationState<MultipleEyesEntity> state, CallbackInfo ci) {
            TdvClientRenderHelper.applyHeadRotation((GeoModel<?>) (Object) this, state, ci);
        }
    }

    @Mixin(value = RottenCorpseModel.class, remap = false)
    public static abstract class RottenCorpseModelMixin {
        @Inject(method = "setCustomAnimations", at = @At("HEAD"), cancellable = true, remap = false)
        private void tdvbugfix$fixHead(RottenCorpseEntity entity, long id, AnimationState<RottenCorpseEntity> state, CallbackInfo ci) {
            TdvClientRenderHelper.applyHeadRotation((GeoModel<?>) (Object) this, state, ci);
        }
    }

    @Mixin(value = RottenCultMemberModel.class, remap = false)
    public static abstract class RottenCultMemberModelMixin {
        @Inject(method = "setCustomAnimations", at = @At("HEAD"), cancellable = true, remap = false)
        private void tdvbugfix$fixHead(RottenCultMemberEntity entity, long id, AnimationState<RottenCultMemberEntity> state, CallbackInfo ci) {
            TdvClientRenderHelper.applyHeadRotation((GeoModel<?>) (Object) this, state, ci);
        }
    }
}
