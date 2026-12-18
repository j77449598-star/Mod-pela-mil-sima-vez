package com.utilidades;

import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

public class Compartimento {
    static boolean equipada(Player p) {
        var c = CuriosApi.getCuriosInventory(p);
        if (c.isEmpty()) return false;
        var h = c.get().getEquippedCurios();
        for (int i = 0; i < h.getSlots(); i++) if (h.getStackInSlot(i).is(Utilidades.MAQUINA.get())) return true;
        return false;
    }

    private static CompoundTag raiz(Player p) {
        CompoundTag root = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, root);
        CompoundTag c = root.getCompound("compartimento");
        root.put("compartimento", c);
        return c;
    }

    static void abrir(ServerPlayer p, int pagina) {
        if (!equipada(p)) { p.sendSystemMessage(Component.literal("Equipe a Maquina no Curios.")); return; }
        String chave = "p" + pagina;
        CompoundTag dados = raiz(p);
        SimpleContainer box = new SimpleContainer(27) {
            @Override
            public void setChanged() {
                super.setChanged();
                ListTag list = new ListTag();
                for (int i = 0; i < getContainerSize(); i++) {
                    ItemStack s = getItem(i);
                    if (s.isEmpty()) continue;
                    CompoundTag c = new CompoundTag();
                    c.putInt("s", i);
                    c.put("i", s.save(p.registryAccess()));
                    list.add(c);
                }
                raiz(p).put(chave, list);
            }
            @Override
            public boolean stillValid(Player pl) { return pl.isAlive() && equipada(pl); }
        };
        ListTag list = dados.getList(chave, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            box.getItems().set(c.getInt("s"), ItemStack.parseOptional(p.registryAccess(), c.getCompound("i")));
        }
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.threeRows(id, inv, box),
                Component.literal("Compartimento " + pagina + "/3")));
    }
}
