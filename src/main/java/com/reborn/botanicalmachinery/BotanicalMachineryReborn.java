package com.reborn.botanicalmachinery;

import com.reborn.botanicalmachinery.core.ModCreativeTab;
import com.reborn.botanicalmachinery.core.Registration;
import com.reborn.botanicalmachinery.proxy.CommonProxy;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.Logger;

/**
 * Entry point of the 1.12.2 port.
 *
 * <p>The registry name / mod id stays {@code botanicalmachinery} on purpose: the
 * texture, model, blockstate and lang files carried over from the 1.15.2 branch
 * all live under {@code assets/botanicalmachinery}, so renaming the id would
 * mean rewriting every asset path for no benefit.
 */
@Mod(
        modid = BotanicalMachineryReborn.MODID,
        name = BotanicalMachineryReborn.NAME,
        version = BotanicalMachineryReborn.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:botania"
)
public class BotanicalMachineryReborn {

    public static final String MODID = "botanicalmachinery";
    public static final String NAME = "Botanical Machinery: Reborn";
    public static final String VERSION = "1.0.0";

    /** Upstream {@code ModGroup}; referenced by every block constructor. */
    public static final CreativeTabs CREATIVE_TAB = new ModCreativeTab();

    @Mod.Instance(MODID)
    public static BotanicalMachineryReborn instance;

    @SidedProxy(
            clientSide = "com.reborn.botanicalmachinery.proxy.ClientProxy",
            serverSide = "com.reborn.botanicalmachinery.proxy.CommonProxy"
    )
    public static CommonProxy proxy;

    public static Logger logger;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        logger.info("Botanical Machinery: Reborn — 1.12.2 port, based on upstream 1.15.2");
        Registration.init();
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }
}
