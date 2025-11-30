package com.poligamer.forgedfoundations.tileentities;

import com.poligamer.forgedfoundations.ForgedFoundations;
import com.poligamer.forgedfoundations.utils.DynamicModel;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

public class TileEntityClayFurnace extends TileEntity {
    public static final ResourceLocation MODEL_LOCATION = new ResourceLocation(ForgedFoundations.MODID, "models/clay_furnace.obj");

    private DynamicModel clientModel;

    public void ensureClientModel() {
        if (!this.worldObj.isRemote) return;
        if (clientModel != null) return;

        try {
            clientModel = DynamicModel.loadOBJ(MODEL_LOCATION);
            clientModel.setupLayers(4, 0.85f);
        } catch (Exception e) {
            ForgedFoundations.LOG.warn("Failed to load client model for TileEntityClayFurnace", e);
            clientModel = null;
        }
    }

    public void clientApplyImpact(float hitX, float hitY, float hitZ) {
        if (!this.worldObj.isRemote) return;
        ensureClientModel();
        if (clientModel == null) return;

        final float rendererScale = 1.0f / 16.0f;
        final float invScale = 1.0f / rendererScale; // 16.0f

        float modelX = (hitX - 0.5f) * invScale;
        float modelY = (hitY) * invScale;
        float modelZ = (hitZ - 0.5f) * invScale;

        float radius = 10f;
        float revealStrength = 5f;

        clientModel.applyImpact(modelX, modelY, modelZ, radius, revealStrength);
    }

    public DynamicModel getClientModel() {
        if (worldObj != null && worldObj.isRemote && clientModel == null) ensureClientModel();
        return clientModel;
    }
}
