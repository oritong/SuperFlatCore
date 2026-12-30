package com.oritong.superflatcore.mixin;

import com.oritong.superflatcore.integration.ezunclear.EzUnclearIntegration;
import com.oritong.superflatcore.integration.mekanism.MekanismRadiationIntegration;
import com.shiory.atomicembers.feature.reactor.blockentity.ReactorInputBlockEntity;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.shiory.atomicembers.feature.reactor.blockentity.ReactorInputBlockEntity", remap = false)
public abstract class AtomicReactorInputBlockEntityMixin {
    @Unique
    private static final Logger SUPER_FLAT_CORE_LOGGER =
            LogManager.getLogger("SuperFlatCore/AtomicReactorInput");

    @Unique
    private static final float SUPER_FLAT_CORE_ACCIDENT_EXPLOSION_RADIUS = 16.0F;

    @Unique
    private static final ThreadLocal<Set<BlockPos>> SUPER_FLAT_CORE_EXECUTING_ACCIDENTS =
            ThreadLocal.withInitial(HashSet::new);

    @Redirect(
            method = "tickReactorSecond",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/fluids/capability/IFluidHandler;fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I"),
            remap = false)
    private int superflatcore$simulateCurrentFluidForSecondary(
            IFluidHandler secondary, FluidStack hardcodedRedSalt, IFluidHandler.FluidAction action) {
        FluidStack current = ((ReactorInputBlockEntity) (Object) this).inputTank().getFluid();
        if (current.isEmpty()) {
            return 0;
        }
        // Upstream hardcodes ModFluids.RED_SALT when probing secondary space; probe the actual input fluid instead.
        return secondary.fill(new FluidStack(current.getFluid(), hardcodedRedSalt.getAmount()), action);
    }

    @Inject(method = "triggerAccident", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$deferAccident(ServerLevel server, BlockPos center, boolean destroyPump,
                                             CallbackInfo ci) {
        Set<BlockPos> executingAccidents = SUPER_FLAT_CORE_EXECUTING_ACCIDENTS.get();
        if (executingAccidents.contains(center)) return;

        AtomicReactorInputBlockEntityInvoker reactor =
                (AtomicReactorInputBlockEntityInvoker) (Object) this;
        if (!EzUnclearIntegration.deferAccident(server, center,
                () -> superflatcore$runAccidentOnServerThread(reactor, server, center, destroyPump))) return;

        ci.cancel();
    }

    @Unique
    private static void superflatcore$runAccidentOnServerThread(
            AtomicReactorInputBlockEntityInvoker reactor, ServerLevel server,
            BlockPos center, boolean destroyPump) {
        Runnable accident = () -> superflatcore$runAccident(reactor, server, center, destroyPump);
        if (server.getServer().isSameThread()) {
            accident.run();
        } else {
            SUPER_FLAT_CORE_LOGGER.info(
                    "EzUnclear released Atomic reactor accident at {}; rescheduling on Server thread.", center);
            server.getServer().execute(accident);
        }
    }

    @Unique
    private static void superflatcore$runAccident(AtomicReactorInputBlockEntityInvoker reactor,
                                                   ServerLevel server, BlockPos center,
                                                   boolean destroyPump) {
        SUPER_FLAT_CORE_LOGGER.info("Executing Atomic reactor accident at {} on Server thread.", center);
        Set<BlockPos> executingAccidents = SUPER_FLAT_CORE_EXECUTING_ACCIDENTS.get();
        executingAccidents.add(center);
        try {
            MekanismRadiationIntegration.radiateReactor(server, center,
                    (ReactorInputBlockEntity) (Object) reactor);
            reactor.superflatcore$triggerAccident(server, center, destroyPump);
            // Use standard ServerLevel#explode so FTB Chunks' ExplosionEvent.DETONATE hook can block terrain damage.
            server.explode(null,
                    center.getX() + 0.5D,
                    center.getY() + 0.5D,
                    center.getZ() + 0.5D,
                    SUPER_FLAT_CORE_ACCIDENT_EXPLOSION_RADIUS,
                    true,
                    Level.ExplosionInteraction.BLOCK);
        } finally {
            executingAccidents.remove(center);
            if (executingAccidents.isEmpty()) SUPER_FLAT_CORE_EXECUTING_ACCIDENTS.remove();
        }
    }
}
