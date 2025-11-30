package com.poligamer.forgedfoundations.renderers;

import com.poligamer.forgedfoundations.ForgedFoundations;
import com.poligamer.forgedfoundations.tileentities.TileEntityClayFurnace;
import com.poligamer.forgedfoundations.utils.DynamicModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public class TileEntityClayFurnaceRenderer extends TileEntitySpecialRenderer {
    public static final ResourceLocation TEXTURE_LOCATION =
        new ResourceLocation(ForgedFoundations.MODID, "textures/models/clay_furnace.png");

    @Override
    public void renderTileEntityAt(TileEntity rawTileEntity, double x, double y, double z, float partialTicks) {
        TileEntityClayFurnace te = (TileEntityClayFurnace) rawTileEntity;
        if (te == null) return;

        DynamicModel model = te.getClientModel();
        if (model == null) {
            return;
        }

        GL11.glPushMatrix();

        GL11.glTranslatef((float) x + 0.5F, (float) y, (float) z + 0.5F);

        float scale = 1.0F / 16.0F;
        GL11.glScalef(scale, scale, scale);

        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_NORMALIZE);

        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE_LOCATION);

        model.render();

        GL11.glDisable(GL11.GL_NORMALIZE);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);

        GL11.glPopMatrix();
    }
}
