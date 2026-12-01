package com.oritong.superflatcore.integration.farmersdelight;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.zip.InflaterInputStream;

/** Exercises template-world NBT without opening or modifying a real save. */
public final class CuttingBoardMigrationTest {
    public static void main(String[] args) throws Exception {
        CompoundTag chunk = TagParser.parseTag("""
                {sections:[{Y:4b,block_states:{palette:[
                  {Name:"minecraft:stone"},
                  {Name:"farmersdelight:cutting_board",Properties:{facing:"west",waterlogged:"true"}}
                ],data:[L;123L,456L]}}],block_entities:[
                  {id:"farmersdelight:cutting_board",x:12,y:64,z:-8,IsItemCarved:1b,
                   Inventory:{Size:1,Items:[{Slot:0,id:"minecraft:iron_pickaxe",Count:1b,tag:{Damage:27}}]}},
                  {id:"minecraft:chest",Items:[{Slot:0,id:"farmersdelight:cutting_board",Count:4b}]}
                ],entities:[{id:"minecraft:item",Item:{id:"farmersdelight:cutting_board",Count:1b}}]}
                """);
        CompoundTag expected = TagParser.parseTag(chunk.toString().replace("farmersdelight:cutting_board", "superflatcore:cutting_board"));
        CuttingBoardMigration.convertChunk(chunk);
        require(chunk.equals(expected), "Migration lost state, coordinates, inventory or item NBT");
        CuttingBoardMigration.convertChunk(chunk);
        require(chunk.equals(expected), "Migration is not idempotent");
        CompoundTag empty = new CompoundTag();
        CuttingBoardMigration.convertChunk(empty);
        require(empty.isEmpty(), "Empty chunks were modified");
        CompoundTag unrelated = TagParser.parseTag("""
                {sections:[{block_states:{palette:[{Name:"farmersdelight:stove"},{Name:"minecraft:oak_planks"}]}}],
                 block_entities:[{id:"farmersdelight:stove",Inventory:{Items:[{id:"minecraft:bone_meal",Count:16b}]}}]}
                """);
        CompoundTag original = unrelated.copy();
        CuttingBoardMigration.convertChunk(unrelated);
        require(unrelated.equals(original), "Unrelated blocks or inventories were modified");
        verifyBundledTemplate();
        System.out.println("Cutting board NBT migration checks passed");
    }

    private static void verifyBundledTemplate() throws Exception {
        int chunks = 0;
        int boards = 0;
        for (String region : new String[] {"r.-1.-1.mca", "r.-1.0.mca", "r.0.-1.mca", "r.0.0.mca"}) {
            try (InputStream stream = CuttingBoardMigrationTest.class.getResourceAsStream(
                    "/world_template/superflatcore/region/" + region)) {
                require(stream != null, "Missing bundled template region " + region);
                byte[] bytes = stream.readAllBytes();
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                for (int slot = 0; slot < 1024; slot++) {
                    int location = buffer.getInt(slot * 4);
                    if (location == 0) continue;
                    int start = (location >>> 8) * 4096;
                    int length = buffer.getInt(start);
                    require(bytes[start + 4] == 2, "Unexpected region compression");
                    try (var data = new DataInputStream(new InflaterInputStream(
                            new ByteArrayInputStream(bytes, start + 5, length - 1)))) {
                        CompoundTag chunk = NbtIo.read(data);
                        CompoundTag before = chunk.copy();
                        CuttingBoardMigration.convertChunk(chunk);
                        for (Tag entity : before.getList("block_entities", Tag.TAG_COMPOUND)) {
                            if ("farmersdelight:cutting_board".equals(((CompoundTag) entity).getString("id"))) boards++;
                        }
                        // The conversion must only rename cutting-board identifiers, even on the real template.
                        String expected = before.toString().replace("farmersdelight:cutting_board", "superflatcore:cutting_board");
                        require(chunk.equals(TagParser.parseTag(expected)), "Template data changed beyond cutting-board identifiers");
                        chunks++;
                    }
                }
            }
        }
        require(chunks > 0, "No bundled template chunks inspected");
        System.out.println("Verified bundled template: " + chunks + " chunks, " + boards + " cutting board(s)");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
