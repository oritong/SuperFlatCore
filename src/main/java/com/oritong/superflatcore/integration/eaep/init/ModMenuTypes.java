package com.oritong.superflatcore.integration.eaep.init;

import com.oritong.chocomocha_core.api.registry.ChocoRegistries;
import com.oritong.chocomocha_core.api.registry.ModRegistry;
import com.oritong.chocomocha_core.api.registry.RegistryEntry;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.menu.LabeledWirelessTransceiverMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;

public final class ModMenuTypes {
    private static final ModRegistry<MenuType<?>> MENUS =
            ChocoRegistries.of(Registries.MENU, SuperFlatCore.MODID);

    public static final RegistryEntry<MenuType<LabeledWirelessTransceiverMenu>> LABELED_WIRELESS_TRANSCEIVER =
            MENUS.register("labeled_wireless_transceiver",
                    () -> IForgeMenuType.create(LabeledWirelessTransceiverMenu::new));

    private ModMenuTypes() {}

    public static void register() {
        MENUS.register();
    }
}
