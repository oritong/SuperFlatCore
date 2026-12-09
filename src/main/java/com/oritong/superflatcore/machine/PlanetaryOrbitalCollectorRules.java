package com.oritong.superflatcore.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

/**
 * Pure geometry and equator-placement rules for {@link PlanetaryOrbitalCollectorMachine}.
 */
public final class PlanetaryOrbitalCollectorRules {
    public static final int EQUATOR_Z_COORD = 8;
    public static final String NOT_AT_EQUATOR_KEY =
            "superflatcore.multiblock.planetary_orbital_collector.not_equator";

    public static final String[][] PATTERN_AISLES = {
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "      A      ",
                    "      A      ",
                    "     ACA     ",
                    "     ACA     ",
                    "   AAACAAA   ",
                    "      A      ",
                    "      A      ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "  A   B   A  ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    " A    B    A ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "    AAAAA    "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "A     B     A",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "   A  B  A   "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "A   B B B   A",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "  A   B   A  "
            },
            {
                    "             ",
                    "             ",
                    "      B      ",
                    "      B      ",
                    "      B      ",
                    "      A      ",
                    "      A      ",
                    "      A      ",
                    "      A      ",
                    "     BAB     ",
                    "A    BAB    A",
                    "A    BAB    A",
                    "A    EAE    A",
                    "     EEE     ",
                    "     EEE     ",
                    "     EEE     ",
                    "     EEE     ",
                    "     EEE     ",
                    "     EEE     ",
                    "      A      ",
                    "      A      ",
                    "  A   B   A  "
            },
            {
                    "      D      ",
                    "      D      ",
                    "     BDB     ",
                    "     BDB     ",
                    "     BDB     ",
                    "     AAA     ",
                    "     AAA     ",
                    "     AAA     ",
                    "A    AAA    A",
                    "A    AAA    A",
                    "C    AAA    C",
                    "C    AAA    C",
                    "CBBBBA ABBBBC",
                    "A    E E    A",
                    "A    E E    A",
                    "     E E     ",
                    "     E E     ",
                    "     EEE     ",
                    "     E E     ",
                    "     AAA     ",
                    "     AAA     ",
                    "  ABBBBBBBA  "
            },
            {
                    "             ",
                    "             ",
                    "      B      ",
                    "      B      ",
                    "      B      ",
                    "      A      ",
                    "      A      ",
                    "      A      ",
                    "      A      ",
                    "     BAB     ",
                    "A    BAB    A",
                    "A    BAB    A",
                    "A    EAE    A",
                    "     EEE     ",
                    "     ESE     ",
                    "     EEE     ",
                    "     EEE     ",
                    "     EEE     ",
                    "     EEE     ",
                    "      A      ",
                    "      A      ",
                    "  A   B   A  "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "A   B B B   A",
                    "    B   B    ",
                    "    B   B    ",
                    "    B   B    ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "  A   B   A  "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "A     B     A",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "   A  B  A   "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    " A    B    A ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "    AAAAA    "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "  A   B   A  ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             "
            },
            {
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "      A      ",
                    "      A      ",
                    "     ACA     ",
                    "     ACA     ",
                    "   AAACAAA   ",
                    "      A      ",
                    "      A      ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             ",
                    "             "
            }
    };

    private PlanetaryOrbitalCollectorRules() {}

    /**
     * Computes the horizontal center of the 13x22x13 pattern from its controller position.
     * The controller sits at aisle 7, column 6 while the structure's central shaft sits at
     * aisle 6, column 6 — one block behind the controller along {@code frontFacing.getOpposite()}.
     */
    public static BlockPos calculateStructureCenter(BlockPos controllerPos, @Nullable Direction frontFacing) {
        if (controllerPos == null) {
            throw new IllegalArgumentException("controllerPos must not be null");
        }
        Direction facing = frontFacing != null ? frontFacing : Direction.NORTH;
        return controllerPos.relative(facing.getOpposite(), 1);
    }

    public static boolean isEquatorZ(int z) {
        return z >= -EQUATOR_Z_COORD && z <= EQUATOR_Z_COORD;
    }

    public static boolean isCenterAtEquator(BlockPos controllerPos, @Nullable Direction frontFacing) {
        return isEquatorZ(calculateStructureCenter(controllerPos, frontFacing).getZ());
    }

    public static int normalizeRecipeTypeIndex(int index, int count) {
        if (count <= 0) {
            return 0;
        }
        return Math.floorMod(index, count);
    }
}
