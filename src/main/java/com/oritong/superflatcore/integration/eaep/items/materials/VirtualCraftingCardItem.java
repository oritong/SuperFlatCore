/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.items.materials;

import appeng.items.materials.UpgradeCardItem;
import com.oritong.chocomocha_core.api.client.TooltipBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Virtual crafting card installed in pattern providers to auto-complete crafts. */
public class VirtualCraftingCardItem extends UpgradeCardItem {
    public VirtualCraftingCardItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack,
                                @Nullable Level level,
                                List<Component> lines,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        new TooltipBuilder()
                .translatable("item.superflatcore.virtual_crafting_card.tooltip_main")
                .translatable("item.superflatcore.virtual_crafting_card.tooltip_detail")
                .appendTo(lines);
    }
}
