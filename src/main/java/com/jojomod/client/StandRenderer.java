package com.jojomod.client;

import com.jojomod.JojoMod;
import com.jojomod.entity.StandEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;

/** Renderiza o Stand a partir do .bbmodel, com animacoes feitas em codigo. */
public class StandRenderer extends EntityRenderer<StandEntity> {
    private static final Map<String, BbModel> CACHE = new HashMap<>();
    private static final float DEG = (float) (Math.PI / 180.0);
    private static final float MODEL_SCALE = 0.92F;

    public StandRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    private static BbModel model(String id) {
        if (!CACHE.containsKey(id)) CACHE.put(id, BbModel.load(id));
        return CACHE.get(id);
    }

    @Override
    public ResourceLocation getTextureLocation(StandEntity e) {
        return ResourceLocation.fromNamespaceAndPath(JojoMod.MOD_ID, "textures/entity/stands/" + e.standId() + ".png");
    }

    // =================== POSE ===================
    private static final class Pose {
        final Map<String, float[]> rot = new HashMap<>();
        float dist, lateral, yOff, alpha = 1F, scale = 1F;

        float[] r(String k) { return rot.computeIfAbsent(k, x -> new float[3]); }

        void set(String k, float rx, float ry, float rz) {
            float[] a = r(k);
            a[0] = rx; a[1] = ry; a[2] = rz;
        }

        void mix(String k, float rx, float ry, float rz, float w) {
            float[] a = r(k);
            a[0] = Mth.lerp(w, a[0], rx);
            a[1] = Mth.lerp(w, a[1], ry);
            a[2] = Mth.lerp(w, a[2], rz);
        }
    }

    private static Pose compute(StandEntity e, Player owner, float pt) {
        Pose p = new Pose();
        float t = e.tickCount + pt;

        float f = Mth.lerp(pt, e.fPrev, e.f);
        float s = Mth.lerp(pt, e.sPrev, e.s);
        float speed = Mth.sqrt(f * f + s * s);
        float moving = Mth.clamp(speed / 0.2F, 0F, 1.4F);
        float fn = Mth.clamp(f / 0.22F, -1F, 1.5F);
        float sn = Mth.clamp(s / 0.22F, -1F, 1F);
        float phase = Mth.lerp(pt, e.walkPhasePrev, e.walkPhase);
        float dir = f >= 0F ? 1F : -1F;
        boolean sprint = owner.isSprinting();
        boolean crouch = owner.isCrouching();
        float idle = 1F - Mth.clamp(moving, 0F, 1F);
        float sway = Mth.sin(t * 0.09F);

        float bodyYaw = Mth.rotLerp(pt, owner.yBodyRotO, owner.yBodyRot);
        float headYaw = Mth.rotLerp(pt, owner.yHeadRotO, owner.yHeadRot);
        float pitch = Mth.lerp(pt, owner.xRotO, owner.getXRot());

        // ----- pose base (flutuando / andando) -----
        float waistX = -14F * fn - (crouch ? 20F : 0F) - (sprint ? 8F : 0F);
        p.set("waist", waistX, 0F, -9F * sn);
        float headRel = Mth.clamp(Mth.wrapDegrees(bodyYaw - headYaw), -70F, 70F);
        p.set("head", -pitch * 0.9F - waistX * 0.5F, headRel, 0F);

        float legSwing = Mth.sin(phase) * 40F * moving * dir;
        float trail = -22F * Mth.clamp(fn, -1F, 1F);
        p.set("right_leg", legSwing + trail + (6F + sway * 3F) * idle, 0F, 2F);
        p.set("left_leg", -legSwing + trail + (3F - sway * 3F) * idle, 0F, -2F);

        float armSwing = Mth.sin(phase) * 36F * moving * dir;
        float armBack = sprint ? -32F : 0F;
        float armOut = sprint ? 15F : 7F;
        p.set("right_arm", -armSwing + armBack + sway * 3F, 0F, armOut);
        p.set("left_arm", armSwing + armBack - sway * 3F, 0F, -armOut);

        p.dist = -0.95F - Mth.clamp(f * 2.0F, -0.35F, 0.35F);
        p.lateral = -Mth.clamp(s * 2.0F, -0.3F, 0.3F);
        p.yOff = 0.10F + Mth.sin(t * 0.12F) * 0.035F - (crouch ? 0.22F : 0F);
        float front = 0F;

        // ----- bate junto com o jogador -----
        float atk = owner.getAttackAnim(pt);
        if (atk > 0F) {
            float sw = Mth.sin(atk * Mth.PI);
            boolean right = (e.punchCounter & 1) == 0;
            p.mix(right ? "right_arm" : "left_arm", 100F, right ? -8F : 8F, 0F, Mth.clamp(sw * 1.8F, 0F, 1F));
            p.mix("waist", p.r("waist")[0] - 6F, right ? 16F : -16F, 0F, sw);
            front = Math.max(front, 0.3F * sw);
        }

        // ----- acao (habilidades / bloqueio) -----
        int act = e.action();
        if (act != StandEntity.ACT_NONE) {
            float a = e.actionAge + pt;
            float w = Mth.clamp(a / 3F, 0F, 1F) * Mth.clamp((e.actionTicks() - a) / 4F, 0F, 1F);
            switch (act) {
                case StandEntity.ACT_BARRAGE -> {
                    float ph = a * 1.57F;
                    float r = 88F * Math.max(0F, Mth.sin(ph));
                    float l = 88F * Math.max(0F, Mth.sin(ph + Mth.PI));
                    p.mix("right_arm", r, 0F, 3F, w);
                    p.mix("left_arm", l, 0F, -3F, w);
                    p.mix("waist", -12F, 12F * Mth.sin(ph), 0F, w);
                    p.mix("head", p.r("head")[0] + 8F, p.r("head")[1], 0F, w);
                    front = Math.max(front, w);
                }
                case StandEntity.ACT_THRUST -> {
                    float ext = Mth.clamp(a / 4F, 0F, 1F);
                    p.mix("right_arm", 92F * ext, 0F, 0F, w);
                    p.mix("left_arm", -15F, 0F, -10F, w);
                    p.mix("waist", -8F, 12F, 0F, w);
                    front = Math.max(front, w);
                }
                case StandEntity.ACT_SPREAD -> {
                    p.mix("right_arm", 20F, 0F, 78F, w);
                    p.mix("left_arm", 20F, 0F, -78F, w);
                    p.mix("head", 15F, 0F, 0F, w);
                    p.mix("waist", 6F, 0F, 0F, w);
                    front = Math.max(front, w);
                }
                case StandEntity.ACT_POSE -> {
                    p.mix("right_arm", 88F, 0F, -8F, w);
                    p.mix("left_arm", 150F, 0F, -25F, w);
                    p.mix("waist", 6F, 0F, 0F, w);
                    p.mix("head", -6F, 0F, 0F, w);
                    front = Math.max(front, w * 0.8F);
                }
                case StandEntity.ACT_GRAB -> {
                    p.mix("right_arm", 70F + 10F * Mth.sin(a * 0.8F), 0F, 10F, w);
                    p.mix("left_arm", -10F, 0F, -5F, w);
                    front = Math.max(front, w * 0.5F);
                }
                case StandEntity.ACT_BLOCK -> {
                    p.mix("right_arm", 82F, 38F, 0F, w);
                    p.mix("left_arm", 82F, -38F, 0F, w);
                    p.mix("waist", -8F, 0F, 0F, w);
                    front = Math.max(front, w);
                }
                default -> { }
            }
        }
        p.dist = Mth.lerp(front, p.dist, 1.0F);

        // ----- aparecer / sumir: sai de dentro do jogador, meio transparente -----
        int ph = e.phase();
        float pe = Mth.clamp((e.phaseAge + pt) / StandEntity.APPEAR_TICKS, 0F, 1F);
        float ka = ph == StandEntity.PHASE_APPEAR ? pe : ph == StandEntity.PHASE_DISAPPEAR ? 1F - pe : 1F;
        float k = ka * ka * (3F - 2F * ka);
        p.dist = Mth.lerp(k, 0.0F, p.dist);
        p.lateral = Mth.lerp(k, 0.0F, p.lateral);
        p.yOff = Mth.lerp(k, 0.15F, p.yOff);
        p.scale = Mth.lerp(k, 0.72F, 1F);
        float aa = Mth.clamp((ka - 0.65F) / 0.35F, 0F, 1F);
        aa = aa * aa * (3F - 2F * aa);
        p.alpha = 0.35F + 0.65F * aa;
        return p;
    }

    // =================== RENDER ===================
    @Override
    public void render(StandEntity entity, float entityYaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        Player owner = entity.ownerPlayer();
        if (owner == null || owner.isSpectator()) return;
        BbModel m = model(entity.standId());
        if (m == null) return;

        Pose pose = compute(entity, owner, pt);

        double ex = Mth.lerp((double) pt, entity.xo, entity.getX());
        double ey = Mth.lerp((double) pt, entity.yo, entity.getY());
        double ez = Mth.lerp((double) pt, entity.zo, entity.getZ());
        double ox = Mth.lerp((double) pt, owner.xo, owner.getX());
        double oy = Mth.lerp((double) pt, owner.yo, owner.getY());
        double oz = Mth.lerp((double) pt, owner.zo, owner.getZ());

        float bodyYaw = Mth.rotLerp(pt, owner.yBodyRotO, owner.yBodyRot);
        double yr = bodyYaw * DEG;
        double fx = -Math.sin(yr), fz = Math.cos(yr);
        double rx = -Math.cos(yr), rz = -Math.sin(yr);
        double wx = ox + fx * pose.dist + rx * pose.lateral;
        double wy = oy + pose.yOff;
        double wz = oz + fz * pose.dist + rz * pose.lateral;

        ps.pushPose();
        ps.translate(wx - ex, wy - ey, wz - ez);
        ps.mulPose(Axis.YP.rotationDegrees(180F - bodyYaw));
        float sc = MODEL_SCALE * pose.scale / 16F;
        ps.scale(sc, sc, sc);

        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(entity)));
        renderNode(m.root, ps, vc, pose, light);
        ps.popPose();
    }

    private static Quaternionf rot(float x, float y, float z) {
        return new Quaternionf().rotationXYZ(x * DEG, y * DEG, z * DEG);
    }

    private void renderNode(BbModel.Node n, PoseStack ps, VertexConsumer vc, Pose pose, int light) {
        ps.pushPose();
        ps.translate(n.ox, n.oy, n.oz);
        float[] a = pose.rot.get(n.key);
        if (a != null) ps.mulPose(rot(a[0], a[1], a[2]));
        if (n.rx != 0F || n.ry != 0F || n.rz != 0F) ps.mulPose(rot(n.rx, n.ry, n.rz));
        ps.translate(-n.ox, -n.oy, -n.oz);

        for (BbModel.Element el : n.elements) renderElement(el, ps, vc, pose.alpha, light);
        for (BbModel.Node c : n.children) renderNode(c, ps, vc, pose, light);
        ps.popPose();
    }

    private void renderElement(BbModel.Element el, PoseStack ps, VertexConsumer vc, float alpha, int light) {
        ps.pushPose();
        ps.translate(el.ox, el.oy, el.oz);
        if (el.rx != 0F || el.ry != 0F || el.rz != 0F) ps.mulPose(rot(el.rx, el.ry, el.rz));
        ps.translate(-el.ox, -el.oy, -el.oz);
        PoseStack.Pose last = ps.last();
        for (BbModel.Quad q : el.quads) {
            for (int i = 0; i < 4; i++) {
                vc.addVertex(last.pose(), q.x[i], q.y[i], q.z[i])
                        .setColor(1F, 1F, 1F, alpha)
                        .setUv(q.u[i], q.v[i])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(last, q.nx, q.ny, q.nz);
            }
        }
        ps.popPose();
    }
}
