package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.function.Consumer;

/** Shared fancy UI boilerplate for custom multiblock controllers. */
final class MultiblockUIHelper {
    private MultiblockUIHelper() {}

    static ModularUI createFancyUI(IFancyUIMachine machine, Player player) {
        return new ModularUI(198, 208, machine, player)
                .widget(new FancyMachineUIWidget(machine, 198, 208));
    }

    static List<IFancyUIProvider> getSubTabs(WorkableMultiblockMachine machine) {
        return machine.getParts().stream()
                .filter(IFancyUIProvider.class::isInstance)
                .map(IFancyUIProvider.class::cast)
                .toList();
    }

    static void attachPartTooltips(WorkableMultiblockMachine machine, TooltipsPanel tooltipsPanel) {
        for (IMultiPart part : machine.getParts()) {
            part.attachFancyTooltipsToController(machine, tooltipsPanel);
        }
    }

    static Widget createDisplayWidget(WorkableMultiblockMachine machine,
                                      Consumer<List<Component>> displayText,
                                      java.util.function.BiConsumer<String, com.lowdragmc.lowdraglib.gui.util.ClickData> clickHandler) {
        var group = new WidgetGroup(0, 0, 190, 125);
        group.addWidget(new DraggableScrollableWidgetGroup(4, 4, 182, 117)
                .setBackground(GuiTextures.DISPLAY)
                .addWidget(new LabelWidget(4, 5, machine.getBlockState().getBlock().getDescriptionId()))
                .addWidget(new ComponentPanelWidget(4, 17, displayText)
                        .setMaxWidthLimit(150)
                        .clickHandler(clickHandler)));
        group.setBackground(GuiTextures.BACKGROUND_INVERSE);
        return group;
    }
}
