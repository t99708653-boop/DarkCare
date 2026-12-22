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
    private static final Identifier WHITE = Identifier.withDefaultNamespace("textures/block/white_concrete.png");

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

    private static ModelPart box(float x, float y, float z, float w, float h, float d) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("c", CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }

    private static Piece p(int attach, int color, float x, float y, float z, float w, float h, float d) {
        return new Piece(attach, color, box(x, y, z, w, h, d), 0, 0, 0, 0, 0);
    }

    private static List<Piece> wingSet(int c1, int c2, float w, float h, float low) {
        List<Piece> l = new ArrayList<>();
        l.add(new Piece(1, c1, box(-w, -4, 0, w, h, 0.8f), -2, 1, 2.6f, 0.5f, 1));
        l.add(new Piece(1, c2, box(-w * 0.75f, h - 6, 0.2f, w * 0.75f, low, 0.8f), -2, 1, 2.6f, 0.5f, 1));
        l.add(new Piece(1, c1, box(0, -4, 0, w, h, 0.8f), 2, 1, 2.6f, -0.5f, -1));
        l.add(new Piece(1, c2, box(0, h - 6, 0.2f, w * 0.75f, low, 0.8f), 2, 1, 2.6f, -0.5f, -1));
        return l;
    }

    private static void init() {
        if (sets != null) {
            return;
        }
        Map<String, List<Piece>> m = new HashMap<>();

        List<Piece> hat = new ArrayList<>();
        hat.add(p(0, 0xD9B96A, -9, -9.2f, -9, 18, 1, 18));
        hat.add(p(0, 0xCFAE5E, -7, -10.2f, -7, 14, 1, 14));
        hat.add(p(0, 0xC4A354, -5, -11.2f, -5, 10, 1, 10));
        hat.add(p(0, 0xB99848, -3, -12.2f, -3, 6, 1, 6));
        hat.add(p(0, 0xA8873C, -1, -13.2f, -1, 2, 1, 2));
        hat.add(p(0, 0x7A2E2E, -4.2f, -8.4f, -4.2f, 8.4f, 0.8f, 8.4f));
        m.put("hat1", hat);

        List<Piece> top = new ArrayList<>();
        top.add(p(0, 0x15151B, -6, -9.2f, -6, 12, 1, 12));
        top.add(p(0, 0x15151B, -4, -15.2f, -4, 8, 6, 8));
        top.add(p(0, 0xA855F7, -4.1f, -10.2f, -4.1f, 8.2f, 1.4f, 8.2f));
        m.put("hat2", top);

        List<Piece> crown = new ArrayList<>();
        crown.add(p(0, 0xFFC857, -4.6f, -10.4f, -4.6f, 9.2f, 2.4f, 9.2f));
        crown.add(p(0, 0xFFC857, -4.6f, -13.4f, -4.6f, 2, 3, 2));
        crown.add(p(0, 0xFFC857, 2.6f, -13.4f, -4.6f, 2, 3, 2));
        crown.add(p(0, 0xFFC857, -4.6f, -13.4f, 2.6f, 2, 3, 2));
        crown.add(p(0, 0xFFC857, 2.6f, -13.4f, 2.6f, 2, 3, 2));
        crown.add(p(0, 0xFF3B6B, -0.8f, -10f, -4.8f, 1.6f, 1.6f, 0.4f));
        m.put("hat3", crown);

        List<Piece> wiz = new ArrayList<>();
        wiz.add(p(0, 0x3B2A6B, -7, -9.2f, -7, 14, 1, 14));
        wiz.add(p(0, 0x3B2A6B, -4.5f, -10.2f, -4.5f, 9, 2, 9));
        wiz.add(p(0, 0x46327E, -3.5f, -12.2f, -3.5f, 7, 2, 7));
        wiz.add(p(0, 0x4A3585, -2.5f, -14.2f, -2.5f, 5, 2, 5));
        wiz.add(p(0, 0x553E9A, -1.5f, -16.2f, -1.5f, 3, 2, 3));
        wiz.add(p(0, 0xFFC857, -0.6f, -17.2f, -0.6f, 1.2f, 1, 1.2f));
        wiz.add(p(0, 0xFFC857, -4.6f, -10.4f, -4.6f, 9.2f, 0.8f, 9.2f));
        m.put("hat4", wiz);

        List<Piece> gl = new ArrayList<>();
        gl.add(p(0, 0x6FD3FF, -3.6f, -5, -4.8f, 3, 2.2f, 0.7f));
        gl.add(p(0, 0x6FD3FF, 0.6f, -5, -4.8f, 3, 2.2f, 0.7f));
        gl.add(p(0, 0x1A1A22, -0.6f, -4.4f, -4.8f, 1.2f, 0.8f, 0.7f));
        gl.add(p(0, 0x1A1A22, -4.6f, -4.6f, -4.8f, 0.8f, 0.8f, 4.8f));
        gl.add(p(0, 0x1A1A22, 3.8f, -4.6f, -4.8f, 0.8f, 0.8f, 4.8f));
        m.put("glasses1", gl);

        List<Piece> bp = new ArrayList<>();
        bp.add(p(1, 0x8B5A2B, -4, 1, 2.2f, 8, 10, 4));
        bp.add(p(1, 0x6B4423, -3, 7, 6.2f, 6, 3, 1.2f));
        bp.add(p(1, 0x3A2A1A, -3.2f, 0, -2.6f, 1.2f, 9, 0.6f));
        bp.add(p(1, 0x3A2A1A, 2, 0, -2.6f, 1.2f, 9, 0.6f));
        m.put("backpack1", bp);

        List<Piece> big = new ArrayList<>();
        big.add(p(1, 0x3D6B4A, -5, -2, 2.2f, 10, 15, 5));
        big.add(p(1, 0x2E5238, -4, 8, 7.2f, 8, 5, 1.5f));
        big.add(p(1, 0xA33B3B, -5.5f, 13.5f, 2.6f, 11, 3, 3.6f));
        big.add(p(1, 0x222222, -3.2f, -1, -2.6f, 1.2f, 10, 0.6f));
        big.add(p(1, 0x222222, 2, -1, -2.6f, 1.2f, 10, 0.6f));
        m.put("backpack2", big);

        List<Piece> mini = new ArrayList<>();
        mini.add(p(1, 0xFF6E9C, -3, 2, 2.2f, 6, 6, 3));
        mini.add(p(1, 0xFF8FB3, -2, 3, 5.2f, 4, 2, 0.8f));
        mini.add(p(1, 0x222222, -3, 2, -2.6f, 0.8f, 5, 0.6f));
        mini.add(p(1, 0x222222, 2.2f, 2, -2.6f, 0.8f, 5, 0.6f));
        m.put("backpack3", mini);

        m.put("wings1", wingSet(0xF4F4FF, 0xC9B8FF, 13, 18, 8));
        m.put("wings2", wingSet(0x3A0F1A, 0xB3202E, 15, 17, 10));
        m.put("wings3", wingSet(0xFF8FD0, 0x6FD3FF, 12, 14, 12));

        List<Piece> pet1 = new ArrayList<>();
        pet1.add(p(2, 0xFF8FB3, -2, -2, -2, 4, 4, 4));
        pet1.add(p(2, 0xFF6E9C, -2, -3.5f, -1.5f, 1.2f, 1.5f, 1.2f));
        pet1.add(p(2, 0xFF6E9C, 0.8f, -3.5f, -1.5f, 1.2f, 1.5f, 1.2f));
        pet1.add(p(2, 0x1A1A22, -1.4f, -1, -2.2f, 0.8f, 0.8f, 0.4f));
        pet1.add(p(2, 0x1A1A22, 0.6f, -1, -2.2f, 0.8f, 0.8f, 0.4f));
        m.put("pet1", pet1);

        List<Piece> pet2 = new ArrayList<>();
        pet2.add(p(2, 0xF4F4FF, -2.2f, -2.4f, -2.2f, 4.4f, 5, 4.4f));
        pet2.add(p(2, 0xF4F4FF, -3.2f, -0.5f, -1f, 1, 2.5f, 2));
        pet2.add(p(2, 0xF4F4FF, 2.2f, -0.5f, -1f, 1, 2.5f, 2));
        pet2.add(p(2, 0x1A1A22, -1.5f, -1.2f, -2.4f, 1, 1, 0.4f));
        pet2.add(p(2, 0x1A1A22, 0.5f, -1.2f, -2.4f, 1, 1, 0.4f));
        pet2.add(p(2, 0xFFC857, -0.5f, 0, -2.4f, 1, 0.8f, 0.4f));
        m.put("pet2", pet2);

        List<Piece> pet3 = new ArrayList<>();
        pet3.add(p(2, 0x5FD36B, -2.5f, -2.5f, -2.5f, 5, 5, 5));
        pet3.add(p(2, 0x3FAF4B, -1.8f, -1.8f, -2.7f, 3.6f, 3.6f, 0.4f));
        pet3.add(p(2, 0x1A1A22, -1.6f, -1.2f, -2.8f, 0.9f, 0.9f, 0.3f));
        pet3.add(p(2, 0x1A1A22, 0.7f, -1.2f, -2.8f, 0.9f, 0.9f, 0.3f));
        m.put("pet3", pet3);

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
        Set<String> set = Cosmetics.forPlayer(pl.getGameProfile().name());
        if (set.isEmpty()) {
            return;
        }
        try {
            init();
            PlayerModel model = getParentModel();
            RenderType type = RenderTypes.entityCutoutNoCull(WHITE);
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
            c.submitModelPart(pc.part(), pose, type, light, OverlayTexture.NO_OVERLAY, null, 0xFF000000 | pc.color(), null);
            pose.popPose();
        }
    }
}
