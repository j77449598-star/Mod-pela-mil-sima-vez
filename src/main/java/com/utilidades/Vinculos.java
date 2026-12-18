package com.utilidades;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;

public class Vinculos {
    private static final Map<String, Long> sumiu = new HashMap<>();
    private static final Map<UUID, Deque<BlockPos>> abertos = new HashMap<>();

    private static CompoundTag tag(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
    static String id(ItemStack s) { return s.isEmpty() ? "" : tag(s).getString("uv"); }
    static void mark(ItemStack s, String id, int gen) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> { t.putString("uv", id); t.putInt("ug", gen); });
    }
    private static boolean chave(ItemStack s) {
        return s.is(Utilidades.USADO.get()) || s.is(Utilidades.CONFIRMADOR.get());
    }

    // dados guardados no jogador (continuam depois da morte)
    private static ListTag dados(Player p) {
        CompoundTag root = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, root);
        ListTag list = root.getList("utilidades", Tag.TAG_COMPOUND);
        root.put("utilidades", list);
        return list;
    }

    static void register(Player p, String id, ItemStack item) {
        CompoundTag c = new CompoundTag();
        c.putString("id", id);
        c.putInt("slot", p.getInventory().selected);
        c.put("item", item.save(p.registryAccess()));
        dados(p).add(c);
    }

    @SubscribeEvent
    public static void usar(PlayerInteractEvent.RightClickBlock e) {
        ItemStack s = e.getItemStack();
        if (!id(s).isEmpty() && !chave(s) && s.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock) {
            e.setCanceled(true);
            return;
        }
        if (e.getLevel().getBlockEntity(e.getPos()) instanceof Container) {
            Deque<BlockPos> d = abertos.computeIfAbsent(e.getEntity().getUUID(), k -> new ArrayDeque<>());
            d.remove(e.getPos());
            d.addFirst(e.getPos().immutable());
            if (d.size() > 10) d.removeLast();
        }
    }

    private static void visitar(Player p, Consumer<ItemStack> f) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) f.accept(p.getInventory().getItem(i));
        f.accept(p.containerMenu.getCarried());
        CuriosApi.getCuriosInventory(p).ifPresent(h -> {
            IItemHandlerModifiable c = h.getEquippedCurios();
            for (int i = 0; i < c.getSlots(); i++) f.accept(c.getStackInSlot(i));
        });
    }

    // tira o original de baús, da tela aberta ou do chão, para não duplicar
    private static ItemStack buscar(ServerPlayer p, String id, int gen) {
        for (var slot : p.containerMenu.slots) {
            ItemStack s = slot.getItem();
            if (igual(s, id, gen)) { ItemStack r = s.copy(); slot.set(ItemStack.EMPTY); return r; }
        }
        for (BlockPos pos : abertos.getOrDefault(p.getUUID(), new ArrayDeque<>())) {
            if (!p.level().isLoaded(pos) || !(p.level().getBlockEntity(pos) instanceof Container c)) continue;
            for (int i = 0; i < c.getContainerSize(); i++)
                if (igual(c.getItem(i), id, gen)) return c.removeItemNoUpdate(i);
        }
        for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64),
                x -> igual(x.getItem(), id, gen))) {
            ItemStack r = e.getItem().copy();
            e.discard();
            return r;
        }
        return ItemStack.EMPTY;
    }

    private static boolean igual(ItemStack s, String id, int gen) {
        return !s.isEmpty() && !chave(s) && id(s).equals(id) && tag(s).getInt("ug") == gen;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0 || !p.isAlive()) return;
        ListTag list = dados(p);
        if (list.isEmpty()) return;

        List<ItemStack> tudo = new ArrayList<>();
        visitar(p, s -> {
            if (s.isEmpty()) return;
            tudo.add(s);
            if (s.getItem() instanceof Mochila)
                s.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().forEach(tudo::add);
        });

        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            String id = c.getString("id");
            int gen = c.getInt("gen");
            boolean usado = false, confirmador = false, achou = false;
            for (ItemStack s : tudo) {
                if (!id(s).equals(id)) continue;
                if (s.is(Utilidades.USADO.get())) usado = true;
                else if (s.is(Utilidades.CONFIRMADOR.get())) confirmador = true;
                else if (tag(s).getInt("ug") < gen) s.setCount(0);   // cópia antiga
                else {
                    achou = true;
                    c.put("item", s.save(p.registryAccess()));
                    int slot = p.getInventory().findSlotMatchingItem(s);
                    if (slot >= 0) c.putInt("slot", slot);
                }
            }
            // sem o receptáculo usado E o confirmador, o item não volta
            if (achou || !usado || !confirmador) { sumiu.remove(id); continue; }
            ItemStack salvo = ItemStack.parseOptional(p.registryAccess(), c.getCompound("item"));
            if (salvo.isEmpty()) continue;
            if (salvo.isDamageableItem() && salvo.getMaxDamage() - salvo.getDamageValue() <= 2) salvo.setDamageValue(0);
            boolean perola = salvo.is(Items.ENDER_PEARL);
            long agora = p.level().getGameTime();
            if (agora - sumiu.computeIfAbsent(id, k -> agora) < (perola ? 200 : 20)) continue;

            int slot = c.getInt("slot");
            if (!p.getInventory().getItem(slot).isEmpty()) slot = p.getInventory().getFreeSlot();
            if (slot < 0) continue;
            ItemStack item = perola ? ItemStack.EMPTY : buscar(p, id, gen);
            if (item.isEmpty()) {
                c.putInt("gen", gen + 1);
                item = salvo;
                mark(item, id, gen + 1);
                c.put("item", item.save(p.registryAccess()));
            }
            p.getInventory().setItem(slot, item);
            sumiu.remove(id);
        }
    }
}
