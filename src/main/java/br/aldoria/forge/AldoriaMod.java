package br.aldoria.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(AldoriaMod.MODID)
public final class AldoriaMod {
    public static final String MODID = "aldoria";

    public AldoriaMod() {
        br.aldoria.forge.net.Network.register();
        br.aldoria.forge.registry.ModContent.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ProfileProvider::register);
    }
}
