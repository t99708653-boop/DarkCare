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
import java.util.List;
import java.util.Set;

/** Слой отрисовки косметики на игроке: каждый предмет собран из цветных кубов. */
public final class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = Identifier.withDefaultNamespace("textures/block/white_concrete.png");

    /** Один куб косметики. attach: 0 - голова, 1 - тело, 2 - центр модели. */
    private record Piece(int attach, int color, ModelPart part, float px, float py, float pz, float yaw, float flap) {
    }

    private static List<Piece> hat;
    private static List<Piece> wings;
    private static List<Piece> pet;
    private static List<Piece> glasses;
    private static List<Piece> backpack;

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

    private static void init() {
        if (hat != null) {
            return;
        }
        hat = new ArrayList<>();
        hat.add(p(0, 0xD9B96A, -9, -9.2f, -9, 18, 1, 18));
        hat.add(p(0, 0xCFAE5E, -7, -10.2f, -7, 14, 1, 14));
        hat.add(p(0, 0xC4A354, -5, -11.2f, -5, 10, 1, 10));
        hat.add(p(0, 0xB99848, -3, -12.2f, -3, 6, 1, 6));
        hat.add(p(0, 0xA8873C, -1, -13.2f, -1, 2, 1, 2));
        hat.add(p(0, 0x7A2E2E, -4.2f, -8.4f, -4.2f, 8.4f, 0.8f, 8.4f));

        glasses = new ArrayList<>();
        glasses.add(p(0, 0x6FD3FF, -3.6f, -5, -4.8f, 3, 2.2f, 0.7f));
        glasses.add(p(0, 0x6FD3FF, 0.6f, -5, -4.8f, 3, 2.2f, 0.7f));
        glasses.add(p(0, 0x1A1A22, -0.6f, -4.4f, -4.8f, 1.2f, 0.8f, 0.7f));
        glasses.add(p(0, 0x1A1A22, -4.6f, -4.6f, -4.8f, 0.8f, 0.8f, 4.8f));
        glasses.add(p(0, 0x1A1A22, 3.8f, -4.6f, -4.8f, 0.8f, 0.8f, 4.8f));

        backpack = new ArrayList<>();
        backpack.add(p(1, 0x8B5A2B, -4, 1, 2.2f, 8, 10, 4));
        backpack.add(p(1, 0x6B4423, -3, 7, 6.2f, 6, 3, 1.2f));
        backpack.add(p(1, 0x3A2A1A, -3.2f, 0, -2.6f, 1.2f, 9, 0.6f));
        backpack.add(p(1, 0x3A2A1A, 2, 0, -2.6f, 1.2f, 9, 0.6f));

        wings = new ArrayList<>();
        // правое и левое крыло: пивот у плеч, раскрытие + взмах
        wings.add(new Piece(1, 0xF4F4FF, box(-13, -4, 0, 13, 18, 0.8f), -2, 1, 2.6f, 0.5f, 1));
        wings.add(new Piece(1, 0xC9B8FF, box(-10, 12, 0.2f, 10, 8, 0.8f), -2, 1, 2.6f, 0.5f, 1));
        wings.add(new Piece(1, 0xF4F4FF, box(0, -4, 0, 13, 18, 0.8f), 2, 1, 2.6f, -0.5f, -1));
        wings.add(new Piece(1, 0xC9B8FF, box(0, 12, 0.2f, 10, 8, 0.8f), 2, 1, 2.6f, -0.5f, -1));

        pet = new ArrayList<>();
        pet.add(p(2, 0xFF8FB3, -2, -2, -2, 4, 4, 4));
        pet.add(p(2, 0xFF6E9C, -2, -3.5f, -1.5f, 1.2f, 1.5f, 1.2f));
        pet.add(p(2, 0xFF6E9C, 0.8f, -3.5f, -1.5f, 1.2f, 1.5f, 1.2f));
        pet.add(p(2, 0x1A1A22, -1.4f, -1, -2.2f, 0.8f, 0.8f, 0.4f));
        pet.add(p(2, 0x1A1A22, 0.6f, -1, -2.2f, 0.8f, 0.8f, 0.4f));
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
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
            if (set.contains("hat")) {
                draw(pose, collector, light, type, hat, model, t, 0, 0);
            }
            if (set.contains("glasses")) {
                draw(pose, collector, light, type, glasses, model, t, 0, 0);
            }
            if (set.contains("backpack")) {
                draw(pose, collector, light, type, backpack, model, t, 0, 0);
            }
            if (set.contains("wings")) {
                draw(pose, collector, light, type, wings, model, t, 0, 0);
            }
            if (set.contains("pet")) {
                float bob = (float) Math.sin(t * 0.12f) * 1.6f;
                draw(pose, collector, light, type, pet, model, t, 17, 3 + bob);
            }
        } catch (Throwable ex) {
            DarkCare.LOGGER.debug("Косметика: {}", ex.toString());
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
