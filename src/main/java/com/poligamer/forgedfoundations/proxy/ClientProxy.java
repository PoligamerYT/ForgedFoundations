package com.poligamer.forgedfoundations.proxy;

import com.poligamer.forgedfoundations.renderers.Renderer;

public class ClientProxy extends CommonProxy
{
    // Override CommonProxy methods here, if you want a different behaviour on the client (e.g. registering renders).
    // Don't forget to call the super methods as well.
    @Override
    public void registerRenders()
    {
        Renderer.register();
    }
}
