package com.oritong.superflatcore.mixin;

import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Item.class)
public interface ItemMaxStackSizeAccessor {
    @Mutable
    @Accessor("maxStackSize")
    void superflatcore$setMaxStackSize(int maxStackSize);
}
