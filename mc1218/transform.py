#!/usr/bin/env python3
"""Rewrites the 1.21.11 sources of DarkCare so that they compile against Minecraft 1.21.8."""
import os, re, sys

root = sys.argv[1]
src = os.path.join(root, 'src/main')


def rw(path, fn):
    s = open(path, encoding='utf-8').read()
    n = fn(s)
    if n != s:
        open(path, 'w', encoding='utf-8').write(n)


def each_java():
    for d, _, fs in os.walk(os.path.join(src, 'java')):
        for f in fs:
            if f.endswith('.java'):
                yield os.path.join(d, f)


def sub(s, a, b, count=0):
    return s.replace(a, b) if count == 0 else s.replace(a, b, count)


def glob(s):
    s = s.replace('net.minecraft.resources.Identifier', 'net.minecraft.resources.ResourceLocation')
    s = re.sub(r'\bIdentifier\b', 'ResourceLocation', s)
    s = s.replace('net.minecraft.client.model.player.PlayerModel', 'net.minecraft.client.model.PlayerModel')
    s = s.replace('AvatarRenderState', 'PlayerRenderState')
    s = s.replace('net.minecraft.client.renderer.entity.player.AvatarRenderer', 'net.minecraft.client.renderer.entity.player.PlayerRenderer')
    s = re.sub(r'\bAvatarRenderer\b', 'PlayerRenderer', s)
    s = s.replace('getGameProfile().name()', 'getGameProfile().getName()')
    s = s.replace('getProfile().name()', 'getProfile().getName()')
    s = s.replace('sender.name()', 'sender.getName()')
    s = s.replace('cam.yRot()', 'cam.getYRot()').replace('cam.xRot()', 'cam.getXRot()')
    s = s.replace('cam.position()', 'cam.getPosition()')
    # input events -> shims
    s = s.replace('net.minecraft.client.input.', 'dev.darkcare.compat.')
    s = re.sub(r'public boolean mouseClicked\(MouseButtonEvent event, boolean doubleClick\) \{',
               'public boolean mouseClicked(double dcMx, double dcMy, int dcBtn) {\n        MouseButtonEvent event = new MouseButtonEvent(dcMx, dcMy, dcBtn);\n        boolean doubleClick = false;', s)
    s = re.sub(r'public boolean mouseReleased\(MouseButtonEvent event\) \{',
               'public boolean mouseReleased(double dcMx, double dcMy, int dcBtn) {\n        MouseButtonEvent event = new MouseButtonEvent(dcMx, dcMy, dcBtn);', s)
    s = re.sub(r'public boolean mouseDragged\(MouseButtonEvent event, double dx, double dy\) \{',
               'public boolean mouseDragged(double dcMx, double dcMy, int dcBtn, double dx, double dy) {\n        MouseButtonEvent event = new MouseButtonEvent(dcMx, dcMy, dcBtn);', s)
    s = re.sub(r'public boolean keyPressed\(KeyEvent event\) \{',
               'public boolean keyPressed(int dcK, int dcS, int dcM) {\n        KeyEvent event = new KeyEvent(dcK, dcS, dcM);', s)
    s = re.sub(r'public boolean charTyped\(CharacterEvent event\) \{',
               'public boolean charTyped(char dcC, int dcM) {\n        CharacterEvent event = new CharacterEvent(dcC, dcM);', s)
    s = s.replace('super.mouseClicked(event, doubleClick)', 'super.mouseClicked(event.x(), event.y(), event.button())')
    s = s.replace('super.mouseReleased(event)', 'super.mouseReleased(event.x(), event.y(), event.button())')
    s = s.replace('super.mouseDragged(event, dx, dy)', 'super.mouseDragged(event.x(), event.y(), event.button(), dx, dy)')
    s = s.replace('super.keyPressed(event)', 'super.keyPressed(event.key(), event.scancode(), event.modifiers())')
    s = s.replace('super.charTyped(event)', 'super.charTyped((char) event.codepoint(), event.modifiers())')
    return s


def container(s):
    return s.replace('darkcare$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {',
                     'darkcare$click(double dcMx, double dcMy, int dcBtn, CallbackInfoReturnable<Boolean> cir) {\n        MouseButtonEvent event = new MouseButtonEvent(dcMx, dcMy, dcBtn);')


def compat(s):
    s = s.replace('private static KeyMapping.Category category;', 'private static final String category = "DarkCare";')
    s = re.sub(r'        if \(category == null\) \{\n            category = KeyMapping\.Category\.register\(id\("main"\)\);\n        \}\n', '', s)
    s = s.replace('InputConstants.isKeyDown(mc.getWindow(), key)', 'InputConstants.isKeyDown(mc.getWindow().getWindow(), key)')
    return s


def darkcare(s):
    s = s.replace('.register((scr, click) -> {', '.register((scr, cmx, cmy, cbtn) -> {')
    s = s.replace('click.button() == 0 && click.x() >= bx && click.x() < bx + 84 && click.y() >= by && click.y() < by + 14',
                  'cbtn == 0 && cmx >= bx && cmx < bx + 84 && cmy >= by && cmy < by + 14')
    return s


def uifont(s):
    s = s.replace('import net.minecraft.network.chat.FontDescription;\n', '')
    s = re.sub(r'new FontDescription\.Resource\((ResourceLocation\.fromNamespaceAndPath\("darkcare", "\w+"\))\)', r'\1', s)
    return s


def cosmetic(s):
    s = s.replace('import net.minecraft.client.renderer.SubmitNodeCollector;', 'import net.minecraft.client.renderer.MultiBufferSource;')
    s = s.replace('import net.minecraft.client.renderer.rendertype.RenderType;', 'import net.minecraft.client.renderer.RenderType;')
    s = s.replace('import net.minecraft.client.renderer.rendertype.RenderTypes;\n', '')
    s = s.replace('@Override\n    public void submit(PoseStack pose, SubmitNodeCollector collector, int light,',
                  '@Override\n    public void render(PoseStack pose, MultiBufferSource collector, int light,')
    s = s.replace('RenderTypes.entityCutoutNoCull', 'RenderType.entityCutoutNoCull')
    s = s.replace('collector.submitModelPart(l.root, pose, type, lt, OverlayTexture.NO_OVERLAY, null, tint, null);',
                  'l.root.render(pose, collector.getBuffer(type), lt, OverlayTexture.NO_OVERLAY, tint);')
    return s


def hand(s):
    return s.replace('net.minecraft.client.renderer.SubmitNodeCollector', 'net.minecraft.client.renderer.MultiBufferSource').replace('SubmitNodeCollector', 'MultiBufferSource')


def avatar_acc(s):
    return s.replace('net.minecraft.world.entity.Avatar', 'net.minecraft.world.entity.player.Player').replace('Avatar.class', 'Player.class')


def nameshow(s):
    s = s.replace('import net.minecraft.world.entity.Avatar;', 'import net.minecraft.client.player.AbstractClientPlayer;')
    s = s.replace('Lnet/minecraft/world/entity/Avatar;', 'Lnet/minecraft/client/player/AbstractClientPlayer;')
    s = s.replace('Avatar entity', 'AbstractClientPlayer entity')
    return s


for p in each_java():
    rw(p, glob)

J = os.path.join(src, 'java/dev/darkcare')
rw(J + '/mixin/ContainerScreenMixin.java', container)
rw(J + '/Compat.java', compat)
rw(J + '/DarkCare.java', darkcare)
rw(J + '/util/UiFont.java', uifont)
rw(J + '/cosmetic/CosmeticLayer.java', cosmetic)
rw(J + '/mixin/HandRenderMixin.java', hand)
rw(J + '/mixin/AvatarAccessor.java', avatar_acc)
rw(J + '/mixin/NameShowMixin.java', nameshow)
rw(src + '/resources/fabric.mod.json', lambda s: s.replace('"~1.21.11"', '"~1.21.8"'))
# mixin strings that point at 1.21.11 classes
rw(src + '/resources/darkcare.mixins.json', lambda s: s)
