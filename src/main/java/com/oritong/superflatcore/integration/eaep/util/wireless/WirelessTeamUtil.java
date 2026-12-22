/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.util.wireless;

import com.oritong.chocomocha_core.api.platform.ChocoPlatform;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

/**
 * 无线收发器队伍工具类
 * 实现FTBTeams软依赖：有FTBTeams时使用队伍UUID，没有时使用玩家UUID
 */
public final class WirelessTeamUtil {
    private static final boolean FTB_TEAMS_LOADED = ChocoPlatform.services().isModLoaded("ftbteams");

    private WirelessTeamUtil() {}

    /**
     * 获取用于无线网络隔离的UUID。
     * 如果安装了FTBTeams且玩家在队伍中，返回队伍UUID（同队玩家共享），否则返回玩家自己的UUID。
     */
    public static UUID getNetworkOwnerUUID(@Nullable ServerLevel level, UUID playerUUID) {
        if (playerUUID == null || !FTB_TEAMS_LOADED || level == null) {
            return playerUUID;
        }
        UUID teamId = FtbTeamsBridge.getTeamId(playerUUID);
        return teamId != null ? teamId : playerUUID;
    }

    /**
     * 获取网络所有者的显示名称（用于UI显示）。
     */
    public static Component getNetworkOwnerName(@Nullable ServerLevel level, UUID playerUUID) {
        if (FTB_TEAMS_LOADED && level != null) {
            Component teamName = FtbTeamsBridge.getTeamName(playerUUID);
            if (teamName != null) {
                return teamName;
            }
        }
        if (level != null) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerUUID);
            if (player != null) {
                return player.getName();
            }
        }
        return Component.literal(playerUUID.toString());
    }

    private static final class FtbTeamsBridge {
        private static final Method API_METHOD;
        private static final Method IS_MANAGER_LOADED;
        private static final Method GET_MANAGER;
        private static final Method GET_TEAM_FOR_PLAYER_ID;
        private static final Method GET_TEAM_ID;
        private static final Method GET_TEAM_NAME;
        private static final boolean AVAILABLE;

        static {
            Method apiMethod = null;
            Method isManagerLoaded = null;
            Method getManager = null;
            Method getTeamForPlayer = null;
            Method getTeamId = null;
            Method getTeamName = null;
            boolean ok = false;
            try {
                Class<?> apiClass = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI");
                apiMethod = apiClass.getMethod("api");
                Class<?> apiInstanceClass = apiMethod.getReturnType();
                isManagerLoaded = apiInstanceClass.getMethod("isManagerLoaded");
                getManager = apiInstanceClass.getMethod("getManager");
                Class<?> managerClass = getManager.getReturnType();
                getTeamForPlayer = managerClass.getMethod("getTeamForPlayerID", UUID.class);
                Class<?> teamClass = Class.forName("dev.ftb.mods.ftbteams.api.Team");
                getTeamId = teamClass.getMethod("getTeamId");
                getTeamName = teamClass.getMethod("getName");
                ok = true;
            } catch (ReflectiveOperationException | LinkageError ignored) {
            }
            API_METHOD = apiMethod;
            IS_MANAGER_LOADED = isManagerLoaded;
            GET_MANAGER = getManager;
            GET_TEAM_FOR_PLAYER_ID = getTeamForPlayer;
            GET_TEAM_ID = getTeamId;
            GET_TEAM_NAME = getTeamName;
            AVAILABLE = ok;
        }

        @Nullable
        private static Object resolveTeam(UUID playerUUID) {
            if (!AVAILABLE || playerUUID == null) {
                return null;
            }
            try {
                Object api = API_METHOD.invoke(null);
                if (api == null || !Boolean.TRUE.equals(IS_MANAGER_LOADED.invoke(api))) {
                    return null;
                }
                Object manager = GET_MANAGER.invoke(api);
                if (manager == null) {
                    return null;
                }
                Object result = GET_TEAM_FOR_PLAYER_ID.invoke(manager, playerUUID);
                if (result instanceof Optional<?> optional) {
                    return optional.orElse(null);
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
            return null;
        }

        @Nullable
        static UUID getTeamId(UUID playerUUID) {
            Object team = resolveTeam(playerUUID);
            if (team == null) {
                return null;
            }
            try {
                return GET_TEAM_ID.invoke(team) instanceof UUID id ? id : null;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return null;
            }
        }

        @Nullable
        static Component getTeamName(UUID playerUUID) {
            Object team = resolveTeam(playerUUID);
            if (team == null) {
                return null;
            }
            try {
                return GET_TEAM_NAME.invoke(team) instanceof Component name ? name : null;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return null;
            }
        }
    }
}
