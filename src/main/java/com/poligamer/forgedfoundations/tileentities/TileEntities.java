package com.poligamer.forgedfoundations.tileentities;

import cpw.mods.fml.common.registry.GameRegistry;

public class TileEntities
{
    public static void register()
    {
        GameRegistry.registerTileEntity(TileEntityClayFurnace.class, "forgedfoundationsClayFurnace");
    }
}
