package com.oritong.superflatcore.client.eaep;

import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.client.gui.widgets.SettingToggleButton;
import com.oritong.superflatcore.integration.eaep.api.SmartBlockingMenu;
import java.util.List;
import net.minecraft.network.chat.Component;

public final class SmartBlockingButton extends SettingToggleButton<YesNo> {
    private final SmartBlockingMenu menu;

    public SmartBlockingButton(SmartBlockingMenu menu) {
        super(Settings.BLOCKING_MODE, YesNo.NO, (button, backwards) -> menu.superflatcore$toggleSmartBlocking());
        this.menu = menu;
    }

    @Override
    public List<Component> getTooltipMessage() {
        return List.of(Component.translatable("gui.superflatcore.smart_blocking"),
                Component.translatable(menu.superflatcore$isSmartBlockingSynced()
                        ? "gui.superflatcore.smart_blocking.enabled" : "gui.superflatcore.smart_blocking.disabled"));
    }

    public void updateState() {
        set(menu.superflatcore$isSmartBlockingSynced() ? YesNo.YES : YesNo.NO);
    }
}
