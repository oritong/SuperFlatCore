package com.oritong.superflatcore.integration.eaep.init;

import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.menu.LabeledWirelessTransceiverMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.*;

public final class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ExtendedAEPlus.MODID);
    public static final RegistryObject<MenuType<LabeledWirelessTransceiverMenu>> LABELED_WIRELESS_TRANSCEIVER = MENUS.register(
            "labeled_wireless_transceiver", () -> IForgeMenuType.create(LabeledWirelessTransceiverMenu::new));
}
