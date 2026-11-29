package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.data.recipe.generated.OreRecipeHandler;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = OreRecipeHandler.class, remap = false)
public abstract class GTOreRecipeHandlerMixin {
    @ModifyArg(
            method = {"processOre", "processRawOre"},
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/gregtechceu/gtceu/data/recipe/builder/GTRecipeBuilder;outputItems(Lnet/minecraft/world/item/ItemStack;)Lcom/gregtechceu/gtceu/data/recipe/builder/GTRecipeBuilder;"),
            index = 0,
            remap = false)
    private static ItemStack superflatcore$tripleCrushedOreOutput(ItemStack output) {
        // Hammering gem ores can yield gems instead of crushed ore.
        if (output.isEmpty() || ChemicalHelper.getPrefix(output.getItem()) != TagPrefix.crushed) {
            return output;
        }
        return output.copyWithCount(output.getCount() * 3);
    }
}
