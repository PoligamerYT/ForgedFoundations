package com.poligamer.forgedfoundations.renderers;

import com.poligamer.forgedfoundations.tileentities.TileEntityClayFurnace;
import cpw.mods.fml.client.registry.ClientRegistry;
import net.minecraftforge.client.model.obj.WavefrontObject;

public class Renderer
{
    public static void register()
    {
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityClayFurnace.class, new TileEntityClayFurnaceRenderer());
    }
}
