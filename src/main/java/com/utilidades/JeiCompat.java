package com.utilidades;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.*;

@JeiPlugin
public class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath(Utilidades.ID, "jei"); }

    private static void info(IRecipeRegistration r, ItemLike item, String texto) {
        r.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM_STACK, Component.literal(texto));
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        info(r, Utilidades.BIGORNA_ITEM.get(), "Clique com o direito. Coloque um Receptaculo no 1o espaco e o item no 2o. Voce recebe o item vinculado, um Receptaculo Usado e um Confirmador.");
        info(r, Utilidades.RECEPTACULO.get(), "Use na Bigorna de Diamante para vincular um item. O item vinculado volta ao inventario se sair dele.");
        info(r, Utilidades.USADO.get(), "Junto com o Confirmador, mantem o vinculo. Se jogar fora, o vinculo acaba.");
        info(r, Utilidades.CONFIRMADOR.get(), "Vem junto do Receptaculo Usado ao vincular. Precisa dos dois no inventario para o item voltar.");
        info(r, Utilidades.MAQUINA.get(), "Equipe no espaco Maquina do Curios. Sobe blocos e escala paredes; segure Espaco + N para subir voando; P abre o compartimento (3 paginas de bau). Sem dano de queda.");
        info(r, Utilidades.MOCHILA_R.get(), "Guarda ate 3 Receptaculos Usados e itens normais. Abra com o botao direito ou com a tecla B (equipada no Curios).");
        info(r, Utilidades.MOCHILA_C.get(), "Guarda Confirmadores e itens do mod. Abra com o botao direito ou com a tecla V (equipada no Curios).");
        info(r, Utilidades.VIDRO_QUEBRADO.get(), "Zumbis o quebram em qualquer dificuldade. Creepers quebram mais. Com um machado Toque Quebrado, clique nele para consertar.");
        info(r, Utilidades.VIDRO_CONSERTADO.get(), "Feito ao consertar o Vidro Quebrado. Este sim dropa ao ser quebrado.");
        info(r, Utilidades.PO_AREIA.get(), "Cai ao quebrar areia sem Toque Suave: normalmente 2 ou 3, raramente 1 ou 4.");
        info(r, Items.SAND, "Só dropa com Toque Suave. Sem ele cai Po de Areia; 4 pos de areia fazem areia de novo.");
    }
}
