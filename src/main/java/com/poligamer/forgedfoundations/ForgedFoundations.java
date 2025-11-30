package com.poligamer.forgedfoundations;

import com.poligamer.forgedfoundations.init.Blocks;
import com.poligamer.forgedfoundations.init.Items;
import com.poligamer.forgedfoundations.renderers.Renderer;
import com.poligamer.forgedfoundations.renderers.TileEntityClayFurnaceRenderer;
import com.poligamer.forgedfoundations.tileentities.TileEntities;
import com.poligamer.forgedfoundations.proxy.CommonProxy;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = ForgedFoundations.MODID, version = Tags.VERSION, name = ForgedFoundations.NAME, acceptedMinecraftVersions = "[1.7.10]")
public class ForgedFoundations
{
    public static final String NAME = "Forged Foundations";
    public static final String MODID = "forgedfoundations";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @SidedProxy(clientSide = "com.poligamer.forgedfoundations.proxy.ClientProxy", serverSide = "com.poligamer.forgedfoundations.proxy.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    // preInit "Run before anything else. Read your config, create blocks, items, etc, and register them with the
    // GameRegistry." (Remove if not needed)
    public void preInit(FMLPreInitializationEvent event)
    {
        Blocks.init();
        Blocks.register();
        Items.init();
        Items.register();
        TileEntities.register();
    }

    @Mod.EventHandler
    // TileEntity, Entity, GUI and Packet Registering
    // load "Do your mod setup. Build whatever data structures you care about. Register recipes." (Remove if not needed)
    public void init(FMLInitializationEvent event)
    {
        proxy.registerRenders();
    }

    @Mod.EventHandler
    // postInit "Handle interaction with other mods, complete your setup based on this." (Remove if not needed)
    public void postInit(FMLPostInitializationEvent event)
    {
    }
}
