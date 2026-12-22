package com.oritong.superflatcore.mixin.client;

import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import java.util.List;

/**
 * GUI customization mods can rebuild a screen's children while a click is
 * being dispatched. Stop iterating if the live child list changes.
 */
@Mixin(ContainerEventHandler.class)
public interface ContainerEventHandlerMouseClickedMixin {
    /**
     * Preserve vanilla click handling while exiting safely when a child
     * rebuilds the screen's listener list during dispatch.
     *
     * @author SuperFlatCore
     * @reason Avoid iterating the live listener list during click callbacks.
     */
    @Overwrite
    default boolean mouseClicked(double mouseX, double mouseY, int button) {
        ContainerEventHandler self = (ContainerEventHandler) this;
        List<? extends GuiEventListener> children = self.children();
        GuiEventListener[] snapshot = children.toArray(GuiEventListener[]::new);
        for (GuiEventListener child : snapshot) {
            if (children.size() != snapshot.length) {
                return false;
            }
            for (int i = 0; i < snapshot.length; i++) {
                if (children.get(i) != snapshot[i]) {
                    return false;
                }
            }
            if (child.mouseClicked(mouseX, mouseY, button)) {
                self.setFocused(child);
                if (button == 0) {
                    self.setDragging(true);
                }
                return true;
            }
        }
        return false;
    }
}
