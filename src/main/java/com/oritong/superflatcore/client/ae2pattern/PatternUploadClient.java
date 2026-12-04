package com.oritong.superflatcore.client.ae2pattern;

import appeng.client.gui.Icon;
import appeng.client.gui.me.items.PatternEncodingTermScreen;
import appeng.client.gui.widgets.IconButton;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.ae2pattern.PatternProvidersPacket;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadCompat;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRequest;
import com.oritong.superflatcore.network.SFNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, value = Dist.CLIENT)
public final class PatternUploadClient {
    private PatternUploadClient() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!PatternUploadCompat.useFallback()
                || !(event.getScreen() instanceof PatternEncodingTermScreen<?> screen)) {
            return;
        }
        var bounds = new Rect2i(screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize());
        var anchor = screen.getStyle().getWidget("encodePattern").resolve(bounds);
        var button = new IconButton(ignored -> {
            if (Screen.hasShiftDown()) {
                SFNetwork.CHANNEL.sendToServer(new PatternUploadRequest(
                        screen.getMenu().containerId, PatternUploadRequest.Action.RETURN_LAST, 0));
            } else {
                var minecraft = Minecraft.getInstance();
                // Like AE2 sub-screens, preserve the open server container while
                // showing a picker; removing the terminal would close its menu.
                minecraft.screen = null;
                minecraft.setScreen(new PatternProviderScreen(screen));
            }
        }) {
            @Override
            protected Icon getIcon() {
                return Icon.ARROW_UP;
            }

            @Override
            public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                var label = Component.translatable(Screen.hasShiftDown()
                        ? "superflatcore.pattern_upload.return_last" : "superflatcore.pattern_upload.title");
                setMessage(label);
                setTooltip(Tooltip.create(label));
                // Scale only the visual; the hitbox matches the 12-pixel button.
                RenderSystem.disableDepthTest();
                RenderSystem.enableBlend();
                graphics.pose().pushPose();
                graphics.pose().translate(getX(), getY(), 0);
                graphics.pose().scale(0.75F, 0.75F, 1);
                Icon.TOOLBAR_BUTTON_BACKGROUND.getBlitter().dest(0, 0).blit(graphics);
                getIcon().getBlitter().dest(0, 0).blit(graphics);
                graphics.pose().popPose();
                RenderSystem.enableDepthTest();
            }

            @Override
            public Rect2i getTooltipArea() {
                return new Rect2i(getX(), getY(), getWidth(), getHeight());
            }
        };
        button.setX(anchor.getX() - 13);
        button.setY(anchor.getY());
        button.setWidth(12);
        button.setHeight(12);
        event.addListener(button);
    }

    public static void receive(PatternProvidersPacket packet) {
        if (PatternUploadCompat.useFallback()
                && Minecraft.getInstance().screen instanceof PatternProviderScreen screen
                && screen.menuId() == packet.menuId()) {
            screen.updateProviders(packet.providers());
        }
    }
}
