/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.ae.wireless;

import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import com.oritong.superflatcore.config.SFConfig;
import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.util.wireless.WirelessTeamUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 标签无线网络注册中心（SavedData）。
 * - 负责标签到频道（频率）的分配与复用；
 * - 创建/销毁虚拟节点，所有收发器连接到同一虚拟节点；
 * - 记录在线端点集合，端点卸载后需调用 unregister。
 */
public class LabelNetworkRegistry extends SavedData {
    public static final String SAVE_ID = ExtendedAEPlus.LEGACY_MODID + "_label_networks";

    private static final long CHANNEL_START = 1_000_000L;

    private final Map<Key, LabelNetwork> networks = new HashMap<>();
    private long nextChannel = CHANNEL_START;

    public static LabelNetworkRegistry get(MinecraftServer server) {
        ServerLevel level = server.getLevel(ServerLevel.OVERWORLD);
        return level.getDataStorage().computeIfAbsent(LabelNetworkRegistry::load, LabelNetworkRegistry::new, SAVE_ID);
    }

    public record LabelNetworkSnapshot(String label, long channel) {}

    public static LabelNetworkRegistry get(ServerLevel level) {
        return get(level.getServer());
    }

    /** 规范化标签：trim；保持大小写敏感。 */
    @Nullable
    public static String normalizeLabel(@Nullable String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.length() > 64) {
            trimmed = trimmed.substring(0, 64);
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (!(Character.isLetterOrDigit(c) || c == '_' || c == '-')) {
                return null;
            }
        }
        return trimmed;
    }

    /** 注册/切换标签。 */
    @Nullable
    public synchronized LabelNetwork register(ServerLevel beLevel, @Nullable String rawLabel,
                                                @Nullable UUID placerId, IWirelessEndpoint endpoint) {
        String label = normalizeLabel(rawLabel);
        if (label == null) return null;

        UUID owner = resolveOwner(beLevel, placerId);
        ResourceKey<Level> networkDim = resolveNetworkDim(beLevel);
        Key key = new Key(networkDim, label, owner);

        boolean dirty = false;
        LabelNetwork network = networks.get(key);
        if (network == null) {
            long channel = allocateChannel();
            network = new LabelNetwork(networkDim, label, owner, channel);
            if (!network.ensureVirtualNode(beLevel)) {
                return null;
            }
            networks.put(key, network);
            dirty = true;
        } else {
            network.ensureVirtualNode(beLevel);
        }

        // Always record the endpoint's real dimension so cross-dimension entries at identical BlockPos never collide.
        dirty |= network.endpoints.add(new EndpointRef(beLevel.dimension(), endpoint.getBlockPos().immutable()));
        if (dirty) {
            setDirty();
        }
        return network;
    }

    /** 注销端点；不自动删除网络，网络的移除需显式调用 removeNetwork。 */
    public synchronized void unregister(IWirelessEndpoint endpoint) {
        ServerLevel level = endpoint.getServerLevel();
        if (level == null) return;
        ResourceKey<Level> endpointDim = level.dimension();
        BlockPos pos = endpoint.getBlockPos();
        boolean changed = false;
        for (LabelNetwork net : networks.values()) {
            changed |= net.endpoints.removeIf(ref -> ref.matches(endpointDim, pos));
        }
        if (changed) {
            setDirty();
        }
    }

    @Nullable
    public synchronized LabelNetwork getNetwork(ServerLevel level, @Nullable String rawLabel, @Nullable UUID placerId) {
        String label = normalizeLabel(rawLabel);
        if (label == null) return null;
        return networks.get(new Key(resolveNetworkDim(level), label, resolveOwner(level, placerId)));
    }

    /** 显式删除一个网络（销毁虚拟节点），仅在 UI “删除” 时调用。 */
    public synchronized boolean removeNetwork(ServerLevel level, @Nullable String rawLabel, @Nullable UUID placerId) {
        String label = normalizeLabel(rawLabel);
        if (label == null) return false;
        LabelNetwork net = networks.remove(new Key(resolveNetworkDim(level), label, resolveOwner(level, placerId)));
        if (net != null) {
            net.destroyVirtualNode();
            setDirty();
            return true;
        }
        return false;
    }

    /** 获取当前玩家所属网络列表（按频道排序）。 */
    public synchronized List<LabelNetworkSnapshot> listNetworks(ServerLevel level, @Nullable UUID placerId) {
        UUID owner = resolveOwner(level, placerId);
        ResourceKey<Level> dimKey = resolveNetworkDim(level);
        List<LabelNetworkSnapshot> list = new ArrayList<>();
        for (Map.Entry<Key, LabelNetwork> entry : networks.entrySet()) {
            Key key = entry.getKey();
            if (!Objects.equals(key.owner(), owner) || !Objects.equals(key.dim(), dimKey)) {
                continue;
            }
            list.add(new LabelNetworkSnapshot(key.label(), entry.getValue().channel()));
        }
        list.sort(Comparator.comparingLong(LabelNetworkSnapshot::channel));
        return list;
    }

    private static UUID resolveOwner(ServerLevel level, @Nullable UUID placerId) {
        return placerId == null
                ? WirelessMasterRegistry.PUBLIC_NETWORK_UUID
                : WirelessTeamUtil.getNetworkOwnerUUID(level, placerId);
    }

    @Nullable
    private static ResourceKey<Level> resolveNetworkDim(ServerLevel level) {
        return SFConfig.EAEP_WIRELESS_CROSS_DIM.get() ? null : level.dimension();
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        tag.putLong("nextChannel", nextChannel);
        ListTag list = new ListTag();
        networks.forEach((k, v) -> {
            CompoundTag nbt = new CompoundTag();
            nbt.putString("label", k.label());
            if (k.dim() != null) {
                nbt.putString("dim", k.dim().location().toString());
            }
            nbt.putUUID("owner", k.owner());
            nbt.putLong("channel", v.channel);
            nbt.put("endpoints", v.saveEndpoints());
            list.add(nbt);
        });
        tag.put("networks", list);
        return tag;
    }

    public static LabelNetworkRegistry load(CompoundTag tag) {
        LabelNetworkRegistry reg = new LabelNetworkRegistry();
        reg.nextChannel = tag.getLong("nextChannel");
        ListTag list = tag.getList("networks", CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag nbt = list.getCompound(i);
            if (!nbt.hasUUID("owner")) {
                continue;
            }
            String label = nbt.getString("label");
            ResourceKey<Level> dim = parseDimension(nbt.getString("dim"));
            UUID owner = nbt.getUUID("owner");
            long channel = nbt.getLong("channel");
            LabelNetwork net = new LabelNetwork(dim, label, owner, channel);
            net.loadEndpoints(nbt.getList("endpoints", CompoundTag.TAG_COMPOUND));
            reg.networks.put(new Key(dim, label, owner), net);
        }
        return reg;
    }

    @Nullable
    private static ResourceKey<Level> parseDimension(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(raw);
        return id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
    }

    private long allocateChannel() {
        if (nextChannel < CHANNEL_START) {
            nextChannel = CHANNEL_START;
        }
        return nextChannel++;
    }

    public record Key(@Nullable ResourceKey<Level> dim, String label, UUID owner) {}

    public static class LabelNetwork {
        @Nullable
        private final ResourceKey<Level> dim; // null 表示跨维共用
        private final String label;
        private final UUID owner;
        private final long channel;
        private final Set<EndpointRef> endpoints = new HashSet<>();

        @Nullable
        private IManagedGridNode managedNode;
        @Nullable
        private VirtualLabelNodeHost virtualHost;

        LabelNetwork(@Nullable ResourceKey<Level> dim, String label, UUID owner, long channel) {
            this.dim = dim;
            this.label = label;
            this.owner = owner;
            this.channel = channel;
        }

        public String label() {
            return label;
        }

        public UUID owner() {
            return owner;
        }

        public long channel() {
            return channel;
        }

        @Nullable
        public ResourceKey<Level> dim() {
            return dim;
        }

        public @Nullable IGridNode node() {
            return managedNode == null ? null : managedNode.getNode();
        }

        public boolean ensureVirtualNode(ServerLevel level) {
            if (managedNode != null && managedNode.getNode() != null) {
                return true;
            }
            ServerLevel hostLevel = dim == null
                    ? level.getServer().getLevel(ServerLevel.OVERWORLD)
                    : level.getServer().getLevel(dim);
            if (hostLevel == null) return false;

            this.virtualHost = new VirtualLabelNodeHost();
            this.managedNode = GridHelper.createManagedNode(virtualHost, NodeListener.INSTANCE);
            this.virtualHost.setManagedNode(this.managedNode);
            this.managedNode.setFlags(GridFlags.DENSE_CAPACITY);
            this.managedNode.setIdlePowerUsage(0.0);
            this.managedNode.setInWorldNode(false);
            this.managedNode.setVisualRepresentation(
                    ModItems.LABELED_WIRELESS_TRANSCEIVER.get().getDefaultInstance());
            this.managedNode.setTagName("label_net_" + label);
            this.managedNode.create(hostLevel, null);
            return true;
        }

        public void destroyVirtualNode() {
            if (managedNode != null) {
                managedNode.destroy();
            }
            managedNode = null;
            virtualHost = null;
        }

        public ListTag saveEndpoints() {
            ListTag list = new ListTag();
            for (EndpointRef ref : endpoints) {
                list.add(ref.save());
            }
            return list;
        }

        public void loadEndpoints(ListTag list) {
            endpoints.clear();
            for (int i = 0; i < list.size(); i++) {
                endpoints.add(EndpointRef.load(list.getCompound(i)));
            }
        }

        public int endpointCount() {
            return endpoints.size();
        }
    }

    public record EndpointRef(@Nullable ResourceKey<Level> dim, BlockPos pos) {
        public boolean matches(ResourceKey<Level> currentDim, BlockPos currentPos) {
            return (dim == null || dim.equals(currentDim)) && pos.equals(currentPos);
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            if (dim != null) {
                tag.putString("dim", dim.location().toString());
            }
            tag.putLong("pos", pos.asLong());
            return tag;
        }

        public static EndpointRef load(CompoundTag tag) {
            return new EndpointRef(parseDimension(tag.getString("dim")), BlockPos.of(tag.getLong("pos")));
        }
    }

    enum NodeListener implements IGridNodeListener<VirtualLabelNodeHost> {
        INSTANCE;

        @Override public void onSaveChanges(VirtualLabelNodeHost host, IGridNode node) {}
        @Override public void onStateChanged(VirtualLabelNodeHost host, IGridNode node, State state) {}
        @Override public void onInWorldConnectionChanged(VirtualLabelNodeHost host, IGridNode node) {}
        @Override public void onGridChanged(VirtualLabelNodeHost host, IGridNode node) {}
        @Override public void onOwnerChanged(VirtualLabelNodeHost host, IGridNode node) {}
    }

    static class VirtualLabelNodeHost implements IInWorldGridNodeHost {
        private IManagedGridNode managedNode;

        void setManagedNode(IManagedGridNode managedNode) {
            this.managedNode = managedNode;
        }

        @Override
        public @Nullable IGridNode getGridNode(@Nullable Direction dir) {
            return managedNode == null ? null : managedNode.getNode();
        }
    }
}
