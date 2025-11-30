package com.poligamer.forgedfoundations.blocks;

import com.poligamer.forgedfoundations.ForgedFoundations;
import com.poligamer.forgedfoundations.renderers.TileEntityClayFurnaceRenderer;
import com.poligamer.forgedfoundations.tileentities.TileEntityClayFurnace;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class BlockClayFurnace extends Block implements ITileEntityProvider
{
    public BlockClayFurnace(Material material)
    {
        super(material);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta)
    {
        return new TileEntityClayFurnace();
    }

    @Override
    public int getRenderType()
    {
        return -1;
    }

    @Override
    public boolean renderAsNormalBlock()
    {
        return false;
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z,
                                    EntityPlayer player, int side,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null) return false;

        Item item = held.getItem();
        boolean isClay = false;
        try {
            if (item == Items.clay_ball) isClay = true;
        } catch (NoSuchFieldError ignored) {}

        if (!isClay) {
            String name = item.getUnlocalizedName();
            if (name != null && name.toLowerCase().contains("clay")) isClay = true;
        }

        if (!isClay) return false;

        if (world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityClayFurnace) {
                TileEntityClayFurnace furnaceTE = (TileEntityClayFurnace) te;
                furnaceTE.clientApplyImpact(hitX, hitY, hitZ);
            } else {
                ForgedFoundations.LOG.warn("onBlockActivated: tile entity not found or wrong type at " + x + "," + y + "," + z);
            }
        } else {
        }

        return true;
    }

}
