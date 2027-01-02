package com.oritong.superflatcore.client;

import appeng.api.client.StorageCellModels;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderManager;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.blackhole.client.BlackHoleBlockEntityRenderer;
import com.oritong.superflatcore.blackhole.client.BlackHoleClient;
import com.oritong.superflatcore.blackhole.client.BlackHoleRender;
import com.oritong.superflatcore.item.DontTouchMeItem;
import com.oritong.superflatcore.registry.SFBlockEntities;
import com.oritong.superflatcore.registry.SFItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SFClientRegistration {
    private static final ResourceLocation INFINITY_CELL_DRIVE_MODEL =
            new ResourceLocation("expatternprovider", "block/drive/infinity_cell");

    private SFClientRegistration() {}

    @SubscribeEvent
    public static void onModConstruction(FMLConstructModEvent event) {
        DynamicRenderManager.register(SuperFlatCore.id("wind_generator"), WindGeneratorDynamicRender.TYPE);
        DynamicRenderManager.register(SuperFlatCore.id("digester_fluid"), DigesterFluidDynamicRender.TYPE);
        MinecraftForge.EVENT_BUS.register(BlackHoleClient.class);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(SFItems.DONT_TOUCH_ME.get(),
                    new ResourceLocation(SFItems.DONT_TOUCH_ME_MODID, "stage"),
                    (stack, level, entity, seed) -> DontTouchMeItem.getStage(stack));
            StorageCellModels.registerModel(SFItems.INFINITE_PROGRAMMED_CIRCUIT_CELL.get(),
                    INFINITY_CELL_DRIVE_MODEL);
        });
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        BlackHoleRender.register(event);
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(TerraPlateMengerRenderer.MODEL_ID);
        event.register(INFINITY_CELL_DRIVE_MODEL);
    }

    @SubscribeEvent
    public static void onRegisterBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SFBlockEntities.CUTTING_BOARD.get(), CuttingBoardRenderer::new);
        event.registerBlockEntityRenderer(SFBlockEntities.BLACK_HOLE.get(), BlackHoleBlockEntityRenderer::new);
    }
}
