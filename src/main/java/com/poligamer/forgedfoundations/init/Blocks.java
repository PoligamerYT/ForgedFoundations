package com.poligamer.forgedfoundations.init;

import com.poligamer.forgedfoundations.blocks.BlockClayFurnace;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

public class Blocks
{
    public static Block CLAY_FURNACE;

    public static void init()
    {
        CLAY_FURNACE = new BlockClayFurnace(Material.rock).setBlockName("ClayFurnace");
    }

    public static void register()
    {
        GameRegistry.registerBlock(CLAY_FURNACE, CLAY_FURNACE.getUnlocalizedName());
    }
}
