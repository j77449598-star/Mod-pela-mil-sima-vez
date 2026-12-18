package com.utilidades;

import java.util.UUID;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class BigornaMenu extends ItemCombinerMenu {
    private String link = "";

    public BigornaMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public BigornaMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(Utilidades.MENU.get(), id, inv, access);
    }

    @Override
    protected ItemCombinerMenuSlotDefinition createInputSlotDefinitions() {
        return ItemCombinerMenuSlotDefinition.create()
                .withSlot(0, 27, 47, s -> s.is(Utilidades.RECEPTACULO.get()))
                .withSlot(1, 76, 47, s -> Vinculos.id(s).isEmpty()
                        && !s.is(Utilidades.USADO.get()) && !s.is(Utilidades.CONFIRMADOR.get()))
                .withResultSlot(2, 134, 47)
                .build();
    }

    @Override
    public void createResult() {
        ItemStack rec = inputSlots.getItem(0), item = inputSlots.getItem(1);
        ItemStack out = ItemStack.EMPTY;
        if (rec.is(Utilidades.RECEPTACULO.get()) && !item.isEmpty() && Vinculos.id(item).isEmpty()) {
            link = player.getUUID() + "/" + UUID.randomUUID();
            out = item.copyWithCount(1);
            Vinculos.mark(out, link, 0);
        }
        resultSlots.setItem(0, out);
        broadcastChanges();
    }

    @Override
    protected boolean mayPickup(Player p, boolean hasStack) { return hasStack; }

    @Override
    protected void onTake(Player p, ItemStack taken) {
        String id = link;
        ItemStack original = inputSlots.getItem(1).copyWithCount(1);
        Vinculos.mark(original, id, 0);
        inputSlots.removeItem(0, 1);
        inputSlots.removeItem(1, 1);
        if (p.level().isClientSide) return;
        Vinculos.register(p, id, original);
        for (ItemStack extra : new ItemStack[] {
                new ItemStack(Utilidades.USADO.get()), new ItemStack(Utilidades.CONFIRMADOR.get()) }) {
            Vinculos.mark(extra, id, 0);
            p.getInventory().placeItemBackInInventory(extra);
        }
    }

    @Override
    protected boolean isValidBlock(BlockState state) { return state.is(Utilidades.BIGORNA.get()); }
}
