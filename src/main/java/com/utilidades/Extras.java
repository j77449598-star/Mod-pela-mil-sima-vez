package com.utilidades;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.*;
import org.joml.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RemoveBlockGoal;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class Extras {
    static final ResourceKey<Enchantment> TOQUE = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(Utilidades.ID, "toque_quebrado"));

    private static net.minecraft.nbt.CompoundTag dados(Player p) {
        var root = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, root);
        return root;
    }

    private static boolean solido(net.minecraft.world.level.Level l, BlockPos p) {
        return !l.getBlockState(p).getCollisionShape(l, p).isEmpty();
    }

    private static final ResourceLocation PASSO = ResourceLocation.fromNamespaceAndPath(Utilidades.ID, "passo");

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        var level = p.level();
        boolean maquina = Compartimento.equipada(p);

        // corpo de pixel: vira "bloco" e rasteja em buracos de 1 bloco
        BlockPos pes = p.blockPosition();
        Direction dir = p.getDirection();
        boolean apertado = solido(level, pes.above()) && !solido(level, pes);
        boolean frente = !solido(level, pes.relative(dir)) && solido(level, pes.relative(dir).above())
                && p.getDeltaMovement().horizontalDistanceSqr() > 0.0001;
        if (!p.isInWater() && !p.getAbilities().flying && (apertado || frente)) p.setForcedPose(Pose.SWIMMING);
        else if (p.getForcedPose() == Pose.SWIMMING) p.setForcedPose(null);

        // maquina: sobe blocos
        var passo = p.getAttribute(Attributes.STEP_HEIGHT);
        if (passo != null) {
            if (maquina && !passo.hasModifier(PASSO))
                passo.addTransientModifier(new AttributeModifier(PASSO, 0.6, AttributeModifier.Operation.ADD_VALUE));
            else if (!maquina && passo.hasModifier(PASSO)) passo.removeModifier(PASSO);
        }
        if (!(p instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        if (sp.tickCount % 10 == 0 && sp.isAlive())
            sl.sendParticles(new DustParticleOptions(new Vector3f(0.85f, 0.85f, 0.95f), 0.6f),
                    sp.getX(), sp.getY() + 1, sp.getZ(), 2, 0.3, 0.5, 0.3, 0);
        // depois de espatifar: os pixels sao puxados de volta
        var d = dados(sp);
        int t = d.getInt("remontar");
        if (t > 0) {
            d.putInt("remontar", t - 1);
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4 + t * 0.3;
                sl.sendParticles(new DustParticleOptions(new Vector3f(0.7f, 0.9f, 1f), 0.7f),
                        sp.getX() + Math.cos(a) * 1.6, sp.getY() + 1, sp.getZ() + Math.sin(a) * 1.6,
                        0, -Math.cos(a) * 0.4, 0, -Math.sin(a) * 0.4, 1);
            }
            if (t == 1) {
                sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.5f);
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            }
        }
    }

    // queda mortal: espatifa soltando pixels e se remonta
    @SubscribeEvent
    public static void dano(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getSource().is(DamageTypeTags.IS_FALL)) return;
        if (Compartimento.equipada(p)) { e.setCanceled(true); return; }
        if (e.getAmount() < p.getHealth()) return;
        e.setCanceled(true);
        p.setHealth(2f);
        p.invulnerableTime = 40;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
        dados(p).putInt("remontar", 40);
        p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(0.9f, 0.9f, 1f), 1.0f),
                p.getX(), p.getY() + 0.5, p.getZ(), 120, 0.6, 0.6, 0.6, 0.15);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GLASS_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
    }

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("utilidades")
            .then(Commands.literal("mochila")
                .then(Commands.literal("r").executes(c -> { Mochila.abrirEquipada(c.getSource().getPlayerOrException(), true); return 1; }))
                .then(Commands.literal("c").executes(c -> { Mochila.abrirEquipada(c.getSource().getPlayerOrException(), false); return 1; })))
            .then(Commands.literal("compartimento")
                .then(Commands.argument("n", IntegerArgumentType.integer(1, 3)).executes(c -> {
                    Compartimento.abrir(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n"));
                    return 1;
                }))));
    }

    // vidro quebrado
    @SubscribeEvent
    public static void zumbi(net.neoforged.neoforge.event.tick.EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof Zombie z) || z.level().isClientSide || z.tickCount % 10 != 0) return;
        var level = z.level();
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return;
        var box = z.getBoundingBox().inflate(0.9, 0, 0.9);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, z.getY(), box.minZ),
                BlockPos.containing(box.maxX, z.getY() + 1, box.maxZ))) {
            if (!level.getBlockState(pos).is(Utilidades.VIDRO_QUEBRADO.get())) continue;
            var d = z.getPersistentData();
            int n = d.getInt("vq") + 1;
            if (n >= 3) { d.putInt("vq", 0); level.destroyBlock(pos.immutable(), false, z); }
            else { d.putInt("vq", n); level.destroyBlockProgress(z.getId(), pos.immutable(), n * 3); }
            break;
        }
    }

    @SubscribeEvent
    public static void creeper(ExplosionEvent.Detonate e) {
        if (!(e.getExplosion().getDirectSourceEntity() instanceof Creeper c)) return;
        for (BlockPos pos : BlockPos.betweenClosed(c.blockPosition().offset(-6, -6, -6), c.blockPosition().offset(6, 6, 6)))
            if (e.getLevel().getBlockState(pos).is(Utilidades.VIDRO_QUEBRADO.get()))
                e.getAffectedBlocks().add(pos.immutable());
    }

    @SubscribeEvent
    public static void consertar(PlayerInteractEvent.RightClickBlock e) {
        var level = e.getLevel();
        if (!level.getBlockState(e.getPos()).is(Utilidades.VIDRO_QUEBRADO.get())) return;
        var enc = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(TOQUE);
        if (!(e.getItemStack().getItem() instanceof AxeItem) || e.getItemStack().getEnchantmentLevel(enc) == 0) return;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(e.getPos(), Utilidades.VIDRO_CONSERTADO.get().defaultBlockState());
            level.playSound(null, e.getPos(), SoundEvents.GLASS_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
        }
        e.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide));
        e.setCanceled(true);
    }
}
