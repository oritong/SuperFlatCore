package com.oritong.superflatcore.client;

import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;
import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.oritong.superflatcore.client.widget.AbilityCandidateSlotWidget;
import com.oritong.superflatcore.util.AbilityPredicateMetadata;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Right-click panning and ability candidate replacement helpers for GTCEu's structure viewer. */
public final class PatternPreviewAbilityHelper {
    private PatternPreviewAbilityHelper() {}

    public static boolean panScene(SceneWidget sceneWidget, double mouseX, double mouseY,
                                   double dragX, double dragY) {
        if (!sceneWidget.isIntractable() || !sceneWidget.isDragging()) {
            return false;
        }
        double viewSize = Math.max(1.0D, Math.min(sceneWidget.getSizeWidth(), sceneWidget.getSizeHeight()));
        double panScale = sceneWidget.getZoom() / viewSize;
        double scaledX = dragX * panScale;
        double scaledY = dragY * panScale;

        double pitch = Math.toRadians(sceneWidget.getRotationPitch());
        double yaw = Math.toRadians(sceneWidget.getRotationYaw());
        float moveX = -(float) (scaledY * Math.sin(yaw) * Math.cos(pitch) + scaledX * Math.sin(pitch));
        float moveY = (float) (scaledY * Math.cos(yaw));
        float moveZ = (float) (-scaledY * Math.sin(yaw) * Math.sin(pitch) + scaledX * Math.cos(pitch));
        Vector3f center = sceneWidget.getCenter();
        sceneWidget.setCenter(center.add(moveX, moveY, moveZ));
        return true;
    }

    public static SlotWidget[] replaceAbilityCandidates(WidgetGroup group, List<SimplePredicate> predicates,
                                                        SlotWidget[] candidates) {
        if (predicates == null || predicates.isEmpty() || candidates == null || candidates.length == 0) {
            return candidates;
        }
        List<SlotWidget> replacement = new ArrayList<>(candidates.length);
        int slotIndex = 0;
        for (SimplePredicate predicate : predicates) {
            if (predicate == null || predicate.candidates == null) {
                continue;
            }
            List<ItemStack> predicateCandidates = predicate.getCandidates().stream()
                    .filter(stack -> stack != null && !stack.isEmpty())
                    .map(ItemStack::copy)
                    .toList();
            if (predicateCandidates.isEmpty() || slotIndex >= candidates.length) {
                continue;
            }

            SlotWidget original = candidates[slotIndex++];
            Set<String> abilityNames = Set.copyOf(AbilityPredicateMetadata.get(predicate));
            if (abilityNames.isEmpty()) {
                replacement.add(original);
                continue;
            }

            group.removeWidget(original);
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.translatable("superflatcore.multiblock.ability.available"));
            abilityNames.stream()
                    .map(name -> Component.translatable("superflatcore.multiblock.ability." + name))
                    .forEach(tooltip::add);
            tooltip.addAll(predicate.getToolTips(null));
            tooltip.add(Component.translatable("superflatcore.multiblock.ability.count", predicateCandidates.size()));
            tooltip.add(Component.translatable("superflatcore.multiblock.ability.click"));

            AbilityCandidateSlotWidget slot = new AbilityCandidateSlotWidget(
                    predicateCandidates, List.copyOf(abilityNames),
                    original.getSelfPositionX(), original.getSelfPositionY());
            slot.setBackgroundTexture(original.getBackgroundTexture());
            slot.setOnAddedTooltips((ignored, list) -> list.addAll(tooltip));
            replacement.add(slot);
            group.addWidget(slot);
        }
        return replacement.toArray(SlotWidget[]::new);
    }
}
