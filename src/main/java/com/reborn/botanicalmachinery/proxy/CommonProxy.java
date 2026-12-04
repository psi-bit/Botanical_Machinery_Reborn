package com.reborn.botanicalmachinery.proxy;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import com.reborn.botanicalmachinery.core.GuiHandler;
import com.reborn.botanicalmachinery.core.ModRecipes;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

/**
 * Server-side / common proxy.
 *
 * <p>Everything that touches {@code net.minecraft.client} lives in
 * {@link ClientProxy}. Registration itself is side-agnostic in 1.12.2
 * ({@code ForgeRegistries}, {@code @ObjectHolder}, ore dictionary), so it happens
 * in {@code Registration.init()} before this proxy is called.
 */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        // 1.12.2 replacement for upstream's ContainerType registration.
        NetworkRegistry.INSTANCE.registerGuiHandler(BotanicalMachineryReborn.instance, new GuiHandler());
    }

    public void init(FMLInitializationEvent event) {
        // Ore dictionary entries, world generation.
    }

    public void postInit(FMLPostInitializationEvent event) {
        // Botania's recipe lists only exist once Botania has finished loading.
        ModRecipes.registerBotaniaRecipes();
        // Diagnostics: dumps the live pure-daisy table so a missing conversion is visible.
        com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalDaisy.logRecipeTable();
    }
}
