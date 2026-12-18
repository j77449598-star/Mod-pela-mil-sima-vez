package com.utilidades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public class BigornaScreen extends AbstractContainerScreen<BigornaMenu> {
    private static final ResourceLocation TEX = ResourceLocation.withDefaultNamespace("textures/gui/container/anvil.png");

    public BigornaScreen(BigornaMenu menu, Inventory inv, Component title) { super(menu, inv, title); }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.blit(TEX, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics g, int x, int y, float partial) {
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
    }

    @EventBusSubscriber(modid = Utilidades.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Registro {
        @SubscribeEvent
        static void telas(RegisterMenuScreensEvent e) { e.register(Utilidades.MENU.get(), BigornaScreen::new); }
    }
}
