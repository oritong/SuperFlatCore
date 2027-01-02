package com.oritong.superflatcore.client;

import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Helper invoked from UnbakedMachineModelMixin to attach the Digester fluid dynamic renderer.
 */
public final class DigesterFluidRenderHooks {
    private DigesterFluidRenderHooks() {}

    public static List<DynamicRender<?, ?>> appendIfDigester(@Nullable MachineDefinition definition,
                                                             @Nullable List<DynamicRender<?, ?>> existing) {
        if (definition == null || !DigesterFluidRenderRules.DIGESTER_ID.equals(definition.getId())) {
            return existing;
        }
        if (existing != null) {
            for (DynamicRender<?, ?> render : existing) {
                if (render instanceof DigesterFluidDynamicRender) {
                    return existing;
                }
            }
        }
        List<DynamicRender<?, ?>> updated = new ArrayList<>(existing == null ? List.of() : existing);
        updated.add(new DigesterFluidDynamicRender());
        return List.copyOf(updated);
    }
}
