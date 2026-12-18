package com.utilidades;

import java.util.function.BooleanSupplier;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CuriosApi;

public class Mochila extends Item {
    private final boolean receptaculos;

    public Mochila(boolean receptaculos) {
        super(new Item.Properties().stacksTo(1));
        this.receptaculos = receptaculos;
    }

    private boolean aceita(Container c, int slot, ItemStack s) {
        if (s.getItem() instanceof Mochila) return false;
        boolean doMod = BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(Utilidades.ID);
        if (!receptaculos) return doMod && !s.is(Utilidades.USADO.get());
        if (!s.is(Utilidades.USADO.get())) return !doMod;
        int usados = 0;
        for (int i = 0; i < c.getContainerSize(); i++)
            if (i != slot && c.getItem(i).is(Utilidades.USADO.get())) usados++;
        return usados < 3;
    }

    static ItemStack achar(Player p, boolean r) {
        Item item = (r ? Utilidades.MOCHILA_R : Utilidades.MOCHILA_C).get();
        var curios = CuriosApi.getCuriosInventory(p);
        if (curios.isPresent()) {
            var h = curios.get().getEquippedCurios();
            for (int i = 0; i < h.getSlots(); i++) if (h.getStackInSlot(i).is(item)) return h.getStackInSlot(i);
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(item)) return p.getInventory().getItem(i);
        return ItemStack.EMPTY;
    }

    static void abrirEquipada(ServerPlayer p, boolean r) {
        ItemStack bag = achar(p, r);
        if (bag.isEmpty()) { p.sendSystemMessage(Component.literal("Voce nao esta com essa mochila.")); return; }
        ((Mochila) bag.getItem()).abrir(p, bag, () -> achar(p, r) == bag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bag = player.getItemInHand(hand);
        if (!level.isClientSide) abrir((ServerPlayer) player, bag, () -> player.getItemInHand(hand) == bag);
        return InteractionResultHolder.sidedSuccess(bag, level.isClientSide);
    }

    private void abrir(ServerPlayer player, ItemStack bag, BooleanSupplier valida) {
        SimpleContainer box = new SimpleContainer(27) {
            @Override
            public void setChanged() {
                super.setChanged();
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
            }
            @Override
            public boolean stillValid(Player p) { return valida.getAsBoolean(); }
        };
        NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        for (int i = 0; i < 27; i++) box.getItems().set(i, items.get(i));
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> menu(id, inv, box, bag), bag.getHoverName()));
    }

    private ChestMenu menu(int id, Inventory inv, Container box, ItemStack bag) {
        ChestMenu menu = new ChestMenu(MenuType.GENERIC_9x3, id, inv, box, 3) {
            @Override
            public void clicked(int slot, int button, ClickType type, Player p) {
                if (slot >= 0 && slot < slots.size() && slots.get(slot).getItem() == bag) return;
                if (type == ClickType.SWAP && button >= 0 && button < 9 && p.getInventory().getItem(button) == bag) return;
                super.clicked(slot, button, type, p);
            }
        };
        for (int i = 0; i < 27; i++) {
            Slot old = menu.slots.get(i);
            int index = i;
            Slot slot = new Slot(box, i, old.x, old.y) {
                @Override
                public boolean mayPlace(ItemStack s) { return aceita(box, index, s); }
            };
            slot.index = i;
            menu.slots.set(i, slot);
        }
        return menu;
    }
}
