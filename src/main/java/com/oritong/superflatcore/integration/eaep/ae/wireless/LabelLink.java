/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.ae.wireless;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridConnection;
import appeng.api.networking.IGridNode;
import appeng.me.service.helpers.ConnectionWrapper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

/**
 * 标签无线收发器的连接器。
 * - 将 BE 的 in-world 节点连接到标签网络的虚拟节点。
 * - 不负责注册/反注册标签，只负责维持物理连接。
 */
public class LabelLink {
    private static final Logger LOGGER = LogManager.getLogger();

    private final IWirelessEndpoint host;
    private final ConnectionWrapper connection = new ConnectionWrapper(null);

    @Nullable
    private LabelNetworkRegistry.LabelNetwork target;

    public LabelLink(IWirelessEndpoint host) {
        this.host = host;
    }

    public void setTarget(@Nullable LabelNetworkRegistry.LabelNetwork target) {
        this.target = target;
        updateStatus();
    }

    public void clearTarget() {
        setTarget(null);
    }

    public boolean isConnected() {
        return connection.getConnection() != null;
    }

    public void updateStatus() {
        if (host.isEndpointRemoved() || target == null) {
            destroyConnection();
            return;
        }
        ServerLevel hostLevel = host.getServerLevel();
        if (hostLevel == null) {
            destroyConnection();
            return;
        }
        // 维度校验：未开启跨维且维度不匹配则断开
        ResourceKey<Level> targetDim = target.dim();
        if (targetDim != null && targetDim != hostLevel.dimension()) {
            destroyConnection();
            return;
        }
        IGridNode hostNode = host.getGridNode();
        IGridNode targetNode = target.node();
        if (hostNode == null || targetNode == null) {
            destroyConnection();
            return;
        }

        try {
            IGridConnection current = connection.getConnection();
            if (current != null) {
                if (connects(current, hostNode, targetNode)) {
                    return;
                }
                safeDestroy(current);
                connection.setConnection(null);
            }
            connection.setConnection(GridHelper.createConnection(hostNode, targetNode));
        } catch (IllegalStateException e) {
            LOGGER.debug("Failed to update label wireless connection at {}: {}", host.getBlockPos(), e.toString());
            destroyConnection();
        }
    }

    public void onUnloadOrRemove() {
        this.target = null;
        destroyConnection();
    }

    private void destroyConnection() {
        IGridConnection current = connection.getConnection();
        if (current != null) {
            IGridNode a = current.a();
            IGridNode b = current.b();
            safeDestroy(current);
            wakeNode(a);
            wakeNode(b);
            connection.setConnection(null);
            return;
        }

        try {
            IGridNode hostNode = this.host.getGridNode();
            IGridNode targetNode = this.target == null ? null : this.target.node();
            if (hostNode == null || targetNode == null) {
                return;
            }
            IGridConnection existing = findExistingConnection(hostNode, targetNode);
            if (existing != null) {
                safeDestroy(existing);
                wakeNode(hostNode);
                wakeNode(targetNode);
            }
        } catch (RuntimeException e) {
            LOGGER.debug("Failed to clean up residual label wireless connection: {}", e.toString());
        }
    }

    private static boolean connects(IGridConnection connection, IGridNode a, IGridNode b) {
        IGridNode ga = connection.a();
        IGridNode gb = connection.b();
        return (ga == a || gb == a) && (ga == b || gb == b);
    }

    private static void safeDestroy(IGridConnection connection) {
        // AE2 EnergyService forbids removeProvider while energy is being extracted;
        // unload/shutdown can hit that race, so log and continue chunk teardown.
        try {
            connection.destroy();
        } catch (RuntimeException e) {
            LOGGER.debug("Ignoring AE2 connection teardown error: {}", e.toString());
        }
    }

    private static void wakeNode(@Nullable IGridNode node) {
        if (node == null) {
            return;
        }
        try {
            var grid = node.getGrid();
            if (grid != null) {
                grid.getTickManager().wakeDevice(node);
            }
        } catch (RuntimeException e) {
            LOGGER.debug("Ignoring AE2 wakeDevice error during teardown: {}", e.toString());
        }
    }

    @Nullable
    private static IGridConnection findExistingConnection(IGridNode a, IGridNode b) {
        try {
            for (IGridConnection gc : a.getConnections()) {
                if (connects(gc, a, b)) {
                    return gc;
                }
            }
        } catch (RuntimeException e) {
            LOGGER.debug("Ignoring AE2 getConnections error during teardown: {}", e.toString());
        }
        return null;
    }
}
