package com.oritong.superflatcore.mixin.diamondcore.bettergtae;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.pattern.EncodedPatternItem;
import com.google.common.collect.BiMap;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.oritong.superflatcore.compat.diamondcore.bettergtae.BetterGtaePatternHelper;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ialdaiaxiariyay.bettergtae.common.machine.multiblock.part.CraftingPatternPartMachine;

import java.util.function.Function;
import java.util.function.Predicate;

@Mixin(value = CraftingPatternPartMachine.class, remap = false)
public abstract class CraftingPatternPartMachineMixin {
    @Shadow
    @Final
    private BiMap<IPatternDetails, CraftingPatternPartMachine.InternalSlot> detailsSlotMap;

    @Redirect(method = "<init>",
            at = @At(value = "INVOKE",
                    target = "Lcom/gregtechceu/gtceu/api/transfer/item/CustomItemStackHandler;setFilter(Ljava/util/function/Predicate;)V"),
            remap = false)
    private void oritongsdiamondcore$allowEncodedPatternItems(CustomItemStackHandler inventory,
                                                              Predicate<ItemStack> originalFilter) {
        inventory.setFilter(stack -> stack.getItem() instanceof EncodedPatternItem);
    }

    @ModifyArg(method = "createUIWidget",
            at = @At(value = "INVOKE",
                    target = "Lcom/gregtechceu/gtceu/integration/ae2/gui/widget/slot/AEPatternViewSlotWidget;setItemHook(Ljava/util/function/Function;)Lcom/gregtechceu/gtceu/api/gui/widget/SlotWidget;"),
            index = 0,
            remap = false)
    private Function<ItemStack, ItemStack> oritongsdiamondcore$showEncodedPatternOutputs(
            Function<ItemStack, ItemStack> originalHook) {
        return stack -> {
            if (!stack.isEmpty() && stack.getItem() instanceof EncodedPatternItem encodedPattern) {
                ItemStack output = encodedPattern.getOutput(stack);
                if (!output.isEmpty()) {
                    return output;
                }
            }
            return originalHook.apply(stack);
        };
    }

    @Inject(method = "pushPattern", at = @At("HEAD"), cancellable = true, remap = false)
    private void oritongsdiamondcore$pushPatternWithRealMultiplier(IPatternDetails patternDetails,
                                                                   KeyCounter[] inputHolder,
                                                                   CallbackInfoReturnable<Boolean> cir) {
        CraftingPatternPartMachine machine = (CraftingPatternPartMachine) (Object) this;
        if (!machine.isFormed() || !machine.getMainNode().isActive()
                || !this.detailsSlotMap.containsKey(patternDetails)
                || !BetterGtaePatternHelper.checkInput(inputHolder)) {
            cir.setReturnValue(false);
            return;
        }
        CraftingPatternPartMachine.InternalSlot slot = this.detailsSlotMap.get(patternDetails);
        GenericStack output = BetterGtaePatternHelper.getPrimaryOutput(patternDetails);
        long multiplier = BetterGtaePatternHelper.calculateMultiplier(patternDetails, inputHolder);
        if (slot == null || output == null || multiplier <= 0) {
            cir.setReturnValue(false);
            return;
        }
        slot.pushPattern(patternDetails, inputHolder);
        machine.outputItems.addTo(output, multiplier);
        cir.setReturnValue(true);
    }
}
