package com.utilidades;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = Utilidades.ID, value = Dist.CLIENT)
public class Teclas {
    static final String CAT = "key.categories.utilidades";
    static final KeyMapping R = new KeyMapping("key.utilidades.mochila_r", InputConstants.KEY_B, CAT);
    static final KeyMapping C = new KeyMapping("key.utilidades.mochila_c", InputConstants.KEY_V, CAT);
    static final KeyMapping VOO = new KeyMapping("key.utilidades.voo", InputConstants.KEY_N, CAT);
    static final KeyMapping COMP = new KeyMapping("key.utilidades.compartimento", InputConstants.KEY_P, CAT);
    private static boolean pAntes;

    @EventBusSubscriber(modid = Utilidades.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Registro {
        @SubscribeEvent
        static void teclas(RegisterKeyMappingsEvent e) { e.register(R); e.register(C); e.register(VOO); e.register(COMP); }
    }

    private static boolean apertada(Minecraft mc, KeyMapping k) {
        return InputConstants.isKeyDown(mc.getWindow().getWindow(), k.getKey().getValue());
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        while (R.consumeClick()) p.connection.sendCommand("utilidades mochila r");
        while (C.consumeClick()) p.connection.sendCommand("utilidades mochila c");
        while (COMP.consumeClick()) { }

        // P abre o compartimento; apertar P de novo troca de pagina
        boolean pAgora = apertada(mc, COMP);
        if (pAgora && !pAntes) {
            if (mc.screen == null) p.connection.sendCommand("utilidades compartimento 1");
            else {
                String t = mc.screen.getTitle().getString();
                if (t.startsWith("Compartimento ")) {
                    int n = t.charAt(14) - '0';
                    p.connection.sendCommand("utilidades compartimento " + (n % 3 + 1));
                }
            }
        }
        pAntes = pAgora;

        Vec3 dm = p.getDeltaMovement();
        if (Compartimento.equipada(p) && mc.screen == null) {
            if (apertada(mc, VOO) && mc.options.keyJump.isDown()) {      // Espaco + N: sobe voando
                p.setDeltaMovement(dm.x, 0.35, dm.z);
                p.fallDistance = 0;
            } else if (p.horizontalCollision && mc.options.keyUp.isDown()) {   // escala paredes
                p.setDeltaMovement(dm.x, 0.25, dm.z);
                p.fallDistance = 0;
            }
        }
        // corpo de pixel: na agua vira barco e flutua
        if (p.isInWater() && !p.isShiftKeyDown() && !p.getAbilities().flying) {
            Vec3 v = p.getDeltaMovement();
            double y = p.isUnderWater() ? Math.min(v.y + 0.06, 0.15) : v.y * 0.3;
            p.setDeltaMovement(v.x * 1.1, y, v.z * 1.1);
        }
    }
}
