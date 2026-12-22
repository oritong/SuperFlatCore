package com.oritong.superflatcore.mixin.client;

import com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;
import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.oritong.superflatcore.client.PatternPreviewAbilityHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Adds right-click panning and fixed ability previews to GTCEu's structure viewer. */
@Mixin(value = PatternPreviewWidget.class, remap = false)
public abstract class PatternPreviewWidgetMixin extends WidgetGroup {
    @Shadow @Final private SceneWidget sceneWidget;
    @Shadow @Final private List<SimplePredicate> predicates;
    @Shadow private SlotWidget[] candidates;

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 1 && PatternPreviewAbilityHelper.panScene(sceneWidget, mouseX, mouseY, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Inject(method = "onPosSelected", at = @At("TAIL"))
    private void superflatcore$replaceAbilityCandidates(BlockPos pos, Direction facing, CallbackInfo ci) {
        this.candidates = PatternPreviewAbilityHelper.replaceAbilityCandidates(this, predicates, candidates);
    }
}
