package com.utilidades;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

// Em buraco de 1 bloco o jogador vira um cubo; na agua vira um barco.
// As duas formas usam a skin do proprio jogador como textura.
@EventBusSubscriber(modid = Utilidades.ID, value = Dist.CLIENT)
public class FormaPixel {
    // regioes da skin (64x64) em pixels: {u0, v0, u1, v1}
    private static final int[] TOPO = {8, 0, 16, 8}, BAIXO = {16, 0, 24, 8};
    private static final int[] FRENTE = {8, 8, 16, 16}, DIREITA = {0, 8, 8, 16},
            ESQUERDA = {16, 8, 24, 16}, COSTAS = {24, 8, 32, 16}, TORSO = {20, 20, 28, 32};

    @SubscribeEvent
    static void render(RenderPlayerEvent.Pre e) {
        var p = e.getEntity();
        if (!(p instanceof AbstractClientPlayer ap) || p.isSpectator()) return;
        boolean agua = p.isInWater();
        boolean bloco = !agua && p.getPose() == Pose.SWIMMING;
        if (!agua && !bloco) return;

        e.setCanceled(true);
        PoseStack ps = e.getPoseStack();
        VertexConsumer vc = e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(ap.getSkin().texture()));
        int luz = e.getPackedLight();
        float yaw = Mth.rotLerp(e.getPartialTick(), p.yBodyRotO, p.yBodyRot);

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        if (bloco) {
            caixa(vc, ps, luz, -0.35f, 0f, -0.35f, 0.35f, 0.7f, 0.35f, TOPO, BAIXO, FRENTE, COSTAS, ESQUERDA, DIREITA);
        } else {
            ps.translate(0, -0.05, 0);
            caixa(vc, ps, luz, -0.45f, 0f, -0.7f, 0.45f, 0.12f, 0.7f, TORSO, TORSO, TORSO, TORSO, TORSO, TORSO);
            caixa(vc, ps, luz, -0.45f, 0.12f, -0.7f, -0.35f, 0.45f, 0.7f, TORSO, TORSO, TORSO, TORSO, TORSO, TORSO);
            caixa(vc, ps, luz, 0.35f, 0.12f, -0.7f, 0.45f, 0.45f, 0.7f, TORSO, TORSO, TORSO, TORSO, TORSO, TORSO);
            caixa(vc, ps, luz, -0.35f, 0.12f, -0.7f, 0.35f, 0.45f, -0.6f, TORSO, TORSO, TORSO, TORSO, TORSO, TORSO);
            caixa(vc, ps, luz, -0.35f, 0.12f, 0.6f, 0.35f, 0.45f, 0.7f, TORSO, TORSO, TORSO, TORSO, TORSO, TORSO);
        }
        ps.popPose();
    }

    private static void caixa(VertexConsumer vc, PoseStack ps, int luz, float x0, float y0, float z0,
                              float x1, float y1, float z1,
                              int[] cima, int[] baixo, int[] norte, int[] sul, int[] oeste, int[] leste) {
        face(vc, ps, luz, cima, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
        face(vc, ps, luz, baixo, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
        face(vc, ps, luz, norte, 0, 0, -1, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0);
        face(vc, ps, luz, sul, 0, 0, 1, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1);
        face(vc, ps, luz, oeste, -1, 0, 0, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0);
        face(vc, ps, luz, leste, 1, 0, 0, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1);
    }

    private static void face(VertexConsumer vc, PoseStack ps, int luz, int[] uv, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        var pose = ps.last();
        float u0 = uv[0] / 64f, v0 = uv[1] / 64f, u1 = uv[2] / 64f, v1 = uv[3] / 64f;
        vert(vc, pose, luz, nx, ny, nz, ax, ay, az, u0, v0);
        vert(vc, pose, luz, nx, ny, nz, bx, by, bz, u1, v0);
        vert(vc, pose, luz, nx, ny, nz, cx, cy, cz, u1, v1);
        vert(vc, pose, luz, nx, ny, nz, dx, dy, dz, u0, v1);
    }

    private static void vert(VertexConsumer vc, PoseStack.Pose pose, int luz, float nx, float ny, float nz,
                             float x, float y, float z, float u, float v) {
        vc.addVertex(pose, x, y, z).setColor(-1).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(pose, nx, ny, nz);
    }
}
