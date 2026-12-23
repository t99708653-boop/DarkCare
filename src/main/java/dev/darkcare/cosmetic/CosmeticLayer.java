package dev.darkcare.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.darkcare.DarkCare;
import dev.darkcare.module.impl.Cosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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

/** Слой отрисовки косметики на игроке: детали из кубов с пиксельными текстурами, анимацией и свечением. */
public final class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("darkcare", "textures/cosmetic/atlas.png");

    /** Анимируемая часть: исходное положение и закон движения. */
    private static final class Anim {
        ModelPart part;
        int kind;
        float bx, by, bz, bxr, byr, bzr;
        float amp, spd, ph;
    }

    /** Один корень модели: одна точка крепления и режим света (обычный или свечение). */
    private static final class Layer {
        int attach;
        boolean glow;
        ModelPart root;
        final List<Anim> anims = new ArrayList<>();
    }

    private static Map<String, List<Layer>> sets;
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

    private static void init() {
        if (sets != null) {
            return;
        }
        Map<String, List<Layer>> all = new HashMap<>();
        for (int si = 0; si < CosmeticData.IDS.length; si++) {
            float[][] groups = CosmeticData.GROUPS[si];
            float[][] pieces = CosmeticData.PIECES[si];
            // ключ: attach*2+glow -> слой
            Map<Integer, MeshDefinition> meshes = new HashMap<>();
            Map<Integer, Layer> layers = new HashMap<>();
            Map<Integer, PartDefinition> groupDefs = new HashMap<>();
            Map<Integer, List<float[]>> animSpecs = new HashMap<>();
            int counter = 0;
            for (float[] p : pieces) {
                int gi = (int) p[0];
                float[] g = groups[gi];
                int attach = (int) g[0];
                int glow = (int) p[17];
                int lk = attach * 2 + glow;
                MeshDefinition mesh = meshes.computeIfAbsent(lk, k -> new MeshDefinition());
                layers.computeIfAbsent(lk, k -> {
                    Layer l = new Layer();
                    l.attach = attach;
                    l.glow = glow == 1;
                    return l;
                });
                int gk = lk * 1000 + gi;
                PartDefinition gd = groupDefs.get(gk);
                if (gd == null) {
                    gd = mesh.getRoot().addOrReplaceChild("g" + gi, CubeListBuilder.create(),
                            PartPose.offsetAndRotation(g[1], g[2], g[3], 0f, g[4], 0f));
                    groupDefs.put(gk, gd);
                    animSpecs.computeIfAbsent(lk, k -> new ArrayList<>()).add(new float[]{0, gi, 0});
                }
                String pn = "p" + (counter++);
                gd.addOrReplaceChild(pn, CubeListBuilder.create().texOffs((int) p[7], (int) p[8])
                        .addBox(p[1], p[2], p[3], p[4], p[5], p[6]),
                        PartPose.offsetAndRotation(p[9], p[10], p[11], 0f, 0f, p[12]));
                if (p[13] != 0) {
                    animSpecs.get(lk).add(new float[]{1, gi, counter - 1, p[13], p[14], p[15], p[16], p[12], p[9], p[10], p[11]});
                }
            }
            List<Layer> list = new ArrayList<>();
            for (Map.Entry<Integer, Layer> en : layers.entrySet()) {
                int lk = en.getKey();
                Layer l = en.getValue();
                l.root = LayerDefinition.create(meshes.get(lk), CosmeticData.ATLAS, CosmeticData.ATLAS).bakeRoot();
                for (float[] a : animSpecs.get(lk)) {
                    Anim an = new Anim();
                    if (a[0] == 0) {
                        float[] g = groups[(int) a[1]];
                        if (g[5] == 0) {
                            continue;
                        }
                        an.part = l.root.getChild("g" + (int) a[1]);
                        an.kind = (int) g[5];
                        an.amp = g[6];
                        an.spd = g[7];
                        an.ph = g[8];
                        an.bx = g[1];
                        an.by = g[2];
                        an.bz = g[3];
                        an.byr = g[4];
                    } else {
                        an.part = l.root.getChild("g" + (int) a[1]).getChild("p" + (int) a[2]);
                        an.kind = (int) a[3];
                        an.amp = a[4];
                        an.spd = a[5];
                        an.ph = a[6];
                        an.bzr = a[7];
                        an.bx = a[8];
                        an.by = a[9];
                        an.bz = a[10];
                    }
                    l.anims.add(an);
                }
                list.add(l);
            }
            all.put(CosmeticData.IDS[si], list);
        }
        sets = all;
    }

    private static void animate(Layer l, float t) {
        for (Anim a : l.anims) {
            float w = t * a.spd + a.ph;
            ModelPart p = a.part;
            switch (a.kind) {
                case 1 -> p.yRot = a.byr + (float) Math.sin(w) * a.amp;
                case 2 -> p.zRot = a.bzr + (float) Math.sin(w) * a.amp;
                case 3 -> p.y = a.by + (float) Math.sin(w) * a.amp;
                case 4 -> {
                    p.x = a.bx + (float) Math.cos(w) * a.amp;
                    p.z = a.bz + (float) Math.sin(w) * a.amp;
                    p.yRot = -w;
                }
                case 5 -> p.xRot = (float) Math.sin(w) * a.amp;
                case 6 -> p.yRot = w;
                case 7 -> {
                    float k = 1f + (float) Math.sin(w) * a.amp;
                    p.yScale = k;
                    p.xScale = 2f - k;
                    p.zScale = 2f - k;
                }
                default -> {
                }
            }
        }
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
                List<Layer> layers = sets.get(norm(raw));
                if (layers == null) {
                    continue;
                }
                drawn++;
                for (Layer l : layers) {
                    animate(l, t);
                    pose.pushPose();
                    switch (l.attach) {
                        case 0 -> model.head.translateAndRotate(pose);
                        case 1 -> model.body.translateAndRotate(pose);
                        default -> {
                        }
                    }
                    int lt = light;
                    int tint = 0xFFFFFFFF;
                    if (l.glow) {
                        lt = 0xF000F0;
                        int v = 200 + (int) (55 * Math.sin(t * 0.15f));
                        tint = 0xFF000000 | (v << 16) | (v << 8) | v;
                    }
                    collector.submitModelPart(l.root, pose, type, lt, OverlayTexture.NO_OVERLAY, null, tint, null);
                    pose.popPose();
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
}
