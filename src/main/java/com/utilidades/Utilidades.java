package com.utilidades;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;

@Mod(Utilidades.ID)
public class Utilidades {
    public static final String ID = "utilidades";
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);

    static final DeferredItem<Item> RECEPTACULO = ITEMS.registerSimpleItem("receptaculo");
    static final DeferredItem<Item> USADO = ITEMS.registerSimpleItem("receptaculo_usado", new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> CONFIRMADOR = ITEMS.registerSimpleItem("confirmador", new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> PO_AREIA = ITEMS.registerSimpleItem("po_areia");
    static final DeferredItem<Item> PO_EXCESSO = ITEMS.registerSimpleItem("po_excesso");
    static final DeferredItem<Item> BARRA = ITEMS.registerSimpleItem("barra_excesso");
    static final DeferredItem<Mochila> MOCHILA_R = ITEMS.register("mochila_receptaculo", () -> new Mochila(true));
    static final DeferredItem<Mochila> MOCHILA_C = ITEMS.register("mochila_confirmador", () -> new Mochila(false));
    static final DeferredBlock<Block> BIGORNA = BLOCKS.register("bigorna_diamante",
            () -> new BigornaBlock(BlockBehaviour.Properties.of().strength(3f).noOcclusion()));
    static final DeferredItem<?> BIGORNA_ITEM = ITEMS.registerSimpleBlockItem(BIGORNA);
    static final DeferredHolder<MenuType<?>, MenuType<BigornaMenu>> MENU = MENUS.register("bigorna",
            () -> new MenuType<>(BigornaMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static final DeferredItem<Item> MAQUINA = ITEMS.registerSimpleItem("maquina", new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> CACO = ITEMS.registerSimpleItem("caco_vidro");
    static final DeferredBlock<Block> VIDRO_QUEBRADO = BLOCKS.register("vidro_quebrado", () -> vidro(0.15f));
    static final DeferredBlock<Block> VIDRO_CONSERTADO = BLOCKS.register("vidro_consertado", () -> vidro(0.3f));
    static final DeferredItem<?> VQ_ITEM = ITEMS.registerSimpleBlockItem(VIDRO_QUEBRADO);
    static final DeferredItem<?> VC_ITEM = ITEMS.registerSimpleBlockItem(VIDRO_CONSERTADO);

    private static Block vidro(float dureza) {
        return new net.minecraft.world.level.block.TransparentBlock(BlockBehaviour.Properties.of()
                .strength(dureza).noOcclusion().sound(net.minecraft.world.level.block.SoundType.GLASS)) {};
    }

    public Utilidades(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES)
                ITEMS.getEntries().forEach(i -> e.accept(i.get()));
        });
        NeoForge.EVENT_BUS.register(Vinculos.class);
        NeoForge.EVENT_BUS.register(Extras.class);
    }
}
