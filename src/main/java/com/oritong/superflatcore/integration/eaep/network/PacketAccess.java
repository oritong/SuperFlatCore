package com.oritong.superflatcore.integration.eaep.network;

import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

final class PacketAccess {
    private PacketAccess() {}
    static boolean canEdit(ServerPlayer player, BlockPos pos) {
        return ExtendedAEPlus.enabled() && player != null && !player.isSpectator()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
                && player.serverLevel().mayInteract(player, pos);
    }
}
