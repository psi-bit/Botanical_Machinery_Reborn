package com.reborn.botanicalmachinery.proxy;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import com.reborn.botanicalmachinery.core.LibNames;
import com.reborn.botanicalmachinery.core.Registration;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Map;

/**
 * Client-side proxy.
 *
 * <p>Upstream's {@code ScreenManager.registerFactory(...)} becomes
 * {@code GuiHandler} + {@code GuiContainer} (later stage), upstream's
 * {@code RenderTypeLookup.setRenderLayer(...)} becomes
 * {@code BlockRenderLayerMap.putBlock(...)}, and model registration is event based
 * in 1.12.2 ({@code ModelRegistryEvent}) instead of being done in the mod
 * constructor.
 *
 * <p>This stage only handles rendering; no GUIs exist yet.
 */
@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
    }

    /**
     * Registers the {@code "inventory"} model variant for every block item, which
     * resolves to {@code assets/botanicalmachinery/models/item/<name>.json}, plus
     * the plain mana emerald item model.
     */
    @SubscribeEvent
    public void onModelRegistry(ModelRegistryEvent event) {
        for (Map.Entry<Block, Item> entry : Registration.BLOCK_ITEMS.entrySet()) {
            ResourceLocation name = entry.getKey().getRegistryName();
            if (name == null) {
                continue;
            }
            ModelLoader.setCustomModelResourceLocation(entry.getValue(), 0,
                    new ModelResourceLocation(name, "inventory"));
        }

        ModelLoader.setCustomModelResourceLocation(Registration.MANA_EMERALD, 0,
                new ModelResourceLocation(new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MANA_EMERALD), "inventory"));
    }
}
