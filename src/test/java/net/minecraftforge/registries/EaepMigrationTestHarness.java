package net.minecraftforge.registries;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonPrimitive;
import com.oritong.superflatcore.integration.eaep.EaepRegistryMigration;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Uses Forge's real registry/codec implementation, without launching or touching a world. */
public final class EaepMigrationTestHarness {
    public static void verify() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        verifyRegistry("item", EaepRegistryMigration.ITEMS);
        verifyRegistry("block", EaepRegistryMigration.BLOCKS);
        verifyRegistry("block_entity_type", EaepRegistryMigration.BLOCK_ENTITIES);
        verifyRegistry("menu", EaepRegistryMigration.MENUS);
        require(EaepRegistryMigration.ITEMS.size() == 11, "Exactly 11 migrated items");
        require(EaepRegistryMigration.BLOCKS.size() == 8, "Exactly 8 migrated blocks");
        require(EaepRegistryMigration.BLOCK_ENTITIES.size() == 3, "Exactly 3 migrated block entity types");
        verifySerializedData();
        for (String path : EaepRegistryMigration.ITEMS) {
            var old = new ResourceLocation("extendedae_plus", path);
            require(EaepRegistryMigration.replacement(old, EaepRegistryMigration.ITEMS, true) == null,
                    "EAEP loaded must disable migration");
        }
        require(EaepRegistryMigration.replacement(new ResourceLocation("extendedae_plus", "assembler_matrix_upload_core"),
                EaepRegistryMigration.ITEMS, false) == null, "Do not migrate excluded EAEP content");
        require(EaepRegistryMigration.replacement(new ResourceLocation("another_mod", "channel_card"),
                EaepRegistryMigration.ITEMS, false) == null, "Do not migrate other namespaces");
        System.out.println("Verified Forge aliases, canonical codec names and missing mappings for 11 items/8 blocks/3 block entities");
    }

    private static void verifySerializedData() {
        try {
            var root = net.minecraft.nbt.TagParser.parseTag("""
                    {id:"extendedae_plus:wireless_transceiver",frequency:93L,master:1b,locked:1b,
                     placerId:[I;1,2,3,4],mirrorMaster:{dimension:"minecraft:overworld",pos:1234L},
                     compat_upgrades:{Items:[{id:"extendedae_plus:channel_card",Count:1b,
                     tag:{channel:93L,ownerUUID:[I;1,2,3,4]}}]},
                     Item:{id:"extendedae_plus:mirror_pattern_binding_tool",Count:1b,
                     tag:{selectedMaster:{dimension:"minecraft:overworld",pos:1234L}}}}
                    """);
            var before = root.copy();
            var name = new ResourceLocation("migration_test", "nbt");
            var builder = new RegistryBuilder<Object>().setName(name)
                    .setDefaultKey(new ResourceLocation("migration_test", "empty"));
            var registry = new ForgeRegistry<>(new RegistryManager("EAEP_NBT_TEST"), name, builder);
            for (String path : EaepRegistryMigration.ITEMS) registry.register(registry.getKeys().size() + 1,
                    new ResourceLocation("superflatcore", path), new Object());
            EaepRegistryMigration.addAliases(registry, EaepRegistryMigration.ITEMS);
            roundTripIds(root, registry);
            var expected = net.minecraft.nbt.TagParser.parseTag(before.toString().replace("extendedae_plus:", "superflatcore:"));
            require(expected.equals(root), "Names change without losing channel, UUID, count, binding or nested upgrade data");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new AssertionError(e);
        }
    }

    private static void roundTripIds(net.minecraft.nbt.Tag tag, IForgeRegistry<Object> registry) {
        if (tag instanceof net.minecraft.nbt.CompoundTag compound) {
            if (compound.contains("id", net.minecraft.nbt.Tag.TAG_STRING)) {
                var value = registry.getCodec().parse(net.minecraft.nbt.NbtOps.INSTANCE, compound.get("id"))
                        .result().orElseThrow();
                compound.put("id", registry.getCodec().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, value)
                        .result().orElseThrow());
            }
            for (String key : compound.getAllKeys()) roundTripIds(compound.get(key), registry);
        } else if (tag instanceof net.minecraft.nbt.ListTag list) {
            for (var child : list) roundTripIds(child, registry);
        }
    }

    private static void verifyRegistry(String type, List<String> paths) {
        var name = new ResourceLocation("migration_test", type);
        var registry = new ForgeRegistry<>(new RegistryManager("EAEP_MIGRATION_TEST"), name,
                new RegistryBuilder<>().setName(name).setDefaultKey(new ResourceLocation("migration_test", "empty")));
        for (String path : paths) registry.register(registry.getKeys().size() + 1,
                new ResourceLocation("superflatcore", path), new Object());
        EaepRegistryMigration.addAliases(registry, paths);
        for (String path : paths) {
            var old = new ResourceLocation("extendedae_plus", path);
            var expected = new ResourceLocation("superflatcore", path);
            Object object = registry.getValue(expected);
            require(object != null && registry.getValue(old) == object, "Old name resolves to same object: " + old);
            require(registry.containsKey(old), "Legacy recipe lookup works: " + old);
            require(!registry.getKeys().contains(old), "Legacy alias is not a duplicate registration");
            require(expected.equals(registry.getKey(object)), "Canonical registry ID is SFC");
            Object decoded = registry.getCodec().parse(JsonOps.INSTANCE, new JsonPrimitive(old.toString()))
                    .result().orElseThrow();
            require(decoded == object, "Old serialized name decodes to Core object");
            var encoded = registry.getCodec().encodeStart(JsonOps.INSTANCE, decoded).result().orElseThrow();
            require(expected.toString().equals(encoded.getAsString()), "Re-saving writes canonical SFC name");
            var mapping = new MissingMappingsEvent.Mapping<>(registry, registry, old, 117);
            mapping.remap(registry.getValue(EaepRegistryMigration.replacement(old, paths, false)));
            require(mapping.action == MissingMappingsEvent.Action.REMAP && mapping.target == object,
                    "Old world's mapping retains the target");
            require(mapping.getId() == 117, "Old numeric ID retained for remapping");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
