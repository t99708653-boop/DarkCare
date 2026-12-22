package dev.darkcare.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.darkcare.DarkCare;
import dev.darkcare.module.impl.Cosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Слой отрисовки косметики на игроке: каждый предмет собран из цветных кубов. */
public final class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    /** Один куб косметики. attach: 0 - голова, 1 - тело, 2 - центр модели. */
    private record Piece(int attach, int color, ModelPart part, float px, float py, float pz, float yaw, float flap) {
    }

    private static Map<String, List<Piece>> sets;
    public static int created;
    public static int submitted;
    public static int drawn;
    public static String lastError = "нет";
    private static boolean reported;

    /** Регистрирует слой у всех рендереров игроков через Fabric API. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register() {
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
                (entityType, renderer, helper, context) -> {
                    if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer) {
                        helper.register(new CosmeticLayer((RenderLayerParent) renderer));
                        created++;
                    }
                });
    }

    public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("darkcare", "textures/cosmetic/atlas.png");

    private static void init() {
        if (sets != null) {
            return;
        }
        Map<String, List<Piece>> m = new HashMap<>();
        for (int i = 0; i < CosmeticData.IDS.length; i++) {
            List<Piece> list = new ArrayList<>();
            for (float[] r : CosmeticData.SETS[i]) {
                MeshDefinition mesh = new MeshDefinition();
                mesh.getRoot().addOrReplaceChild("c", CubeListBuilder.create().texOffs((int) r[7], (int) r[8])
                        .addBox(r[1], r[2], r[3], r[4], r[5], r[6]), PartPose.ZERO);
                ModelPart part = LayerDefinition.create(mesh, CosmeticData.ATLAS, CosmeticData.ATLAS).bakeRoot();
                list.add(new Piece((int) r[0], 0xFFFFFF, part, r[9], r[10], r[11], r[12], r[13]));
            }
            m.put(CosmeticData.IDS[i], list);
        }
        sets = m;
    }

    /** "hat" (старое имя) = "hat1". */
    private static String norm(String id) {
        return Character.isDigit(id.charAt(id.length() - 1)) ? id : id + "1";
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        submitted++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || state.isInvisible) {
            return;
        }
        Entity e = mc.level.getEntity(state.id);
        if (!(e instanceof AbstractClientPlayer pl)) {
            return;
        }
        Set<String> set = Cosmetics.forPlayer(pl);
        if (set.isEmpty()) {
            return;
        }
        try {
            init();
            PlayerModel model = getParentModel();
            RenderType type = RenderTypes.entityCutoutNoCull(ATLAS);
            float t = state.ageInTicks;
            for (String raw : set) {
                if (raw.isEmpty()) {
                    continue;
                }
                String id = norm(raw);
                drawn++;
                List<Piece> pieces = sets.get(id);
                if (pieces == null) {
                    continue;
                }
                if (id.startsWith("pet")) {
                    float bob = (float) Math.sin(t * 0.12f) * 1.6f;
                    draw(pose, collector, light, type, pieces, model, t, 17, 3 + bob);
                } else {
                    draw(pose, collector, light, type, pieces, model, t, 0, 0);
                }
            }
        } catch (Throwable ex) {
            lastError = ex.toString();
            DarkCare.LOGGER.error("Косметика", ex);
            if (!reported) {
                reported = true;
                dev.darkcare.module.impl.Friends.say("Ошибка косметики: " + ex);
            }
        }
    }

    private void draw(PoseStack pose, SubmitNodeCollector c, int light, RenderType type, List<Piece> pieces,
                      PlayerModel model, float t, float offX, float offY) {
        for (Piece pc : pieces) {
            pose.pushPose();
            switch (pc.attach()) {
                case 0 -> model.head.translateAndRotate(pose);
                case 1 -> model.body.translateAndRotate(pose);
                default -> pose.translate(offX / 16f, offY / 16f, 0);
            }
            if (pc.px() != 0 || pc.pz() != 0) {
                pose.translate(pc.px() / 16f, pc.py() / 16f, pc.pz() / 16f);
                float flap = (float) Math.sin(t * 0.18f) * 0.22f * pc.flap();
                pose.mulPose(Axis.YP.rotation(pc.yaw() + flap));
            }
            c.submitModelPart(pc.part(), pose, type, light, OverlayTexture.NO_OVERLAY, null, 0xFFFFFFFF, null);
            pose.popPose();
        }
    }
}
