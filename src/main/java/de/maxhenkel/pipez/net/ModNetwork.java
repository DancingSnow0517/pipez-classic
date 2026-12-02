package de.maxhenkel.pipez.net;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import de.maxhenkel.pipez.PipezMod;

public final class ModNetwork {

    public static SimpleNetworkWrapper INSTANCE;

    private ModNetwork() {}

    public static void init() {
        INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel(PipezMod.MODID);
        int id = 0;
        INSTANCE
            .registerMessage(CycleDistributionMessage.Handler.class, CycleDistributionMessage.class, id++, Side.SERVER);
        INSTANCE
            .registerMessage(CycleRedstoneModeMessage.Handler.class, CycleRedstoneModeMessage.class, id++, Side.SERVER);
        INSTANCE.registerMessage(CycleFilterModeMessage.Handler.class, CycleFilterModeMessage.class, id++, Side.SERVER);
        INSTANCE.registerMessage(UpdateFilterMessage.Handler.class, UpdateFilterMessage.class, id++, Side.SERVER);
        INSTANCE.registerMessage(RemoveFilterMessage.Handler.class, RemoveFilterMessage.class, id++, Side.SERVER);
        INSTANCE.registerMessage(EditFilterMessage.Handler.class, EditFilterMessage.class, id++, Side.SERVER);
        INSTANCE.registerMessage(OpenExtractMessage.Handler.class, OpenExtractMessage.class, id++, Side.SERVER);
        INSTANCE.registerMessage(SyncFilterMessage.Handler.class, SyncFilterMessage.class, id++, Side.CLIENT);
    }
}
