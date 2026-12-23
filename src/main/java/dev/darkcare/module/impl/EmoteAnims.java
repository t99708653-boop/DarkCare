package dev.darkcare.module.impl;

import net.minecraft.client.model.player.PlayerModel;

/** Позы эмоций и танцев (чисто клиентские, меняют позу модели своего игрока). */
public final class EmoteAnims {
    public static final String[] NAMES = {"Apple dance", "Глитч", "Dai Dai", "Горилла", "Espresso", "Флосс",
            "Робот", "Волна", "Диско", "Бег на месте", "Победа", "Праздничный прыжок"};

    private EmoteAnims() {
    }

    private static double rnd(long k) {
        double x = Math.sin(k * 12.9898 + 78.233) * 43758.5453;
        return (x - Math.floor(x)) * 2.0 - 1.0;
    }

    private static void bob(PlayerModel m, double amount) {
        float b = (float) amount;
        m.head.y -= b;
        m.body.y -= b;
        m.rightArm.y -= b;
        m.leftArm.y -= b;
        m.rightLeg.y -= b * 0.2f;
        m.leftLeg.y -= b * 0.2f;
    }

    public static void apply(PlayerModel m, int idx, double t) {
        double s;
        switch (idx) {
            case 0 -> { // Apple dance: покачивание рук и корпуса
                s = Math.sin(t * 5);
                m.rightArm.xRot = (float) (-0.6 + s * 0.5);
                m.rightArm.zRot = (float) (0.9 + s * 0.2);
                m.leftArm.xRot = (float) (-0.6 - s * 0.5);
                m.leftArm.zRot = (float) (-0.9 - s * 0.2);
                m.body.zRot = (float) (s * 0.12);
                m.head.zRot = (float) (-s * 0.15);
                m.rightLeg.xRot = (float) (s * 0.3);
                m.leftLeg.xRot = (float) (-s * 0.3);
            }
            case 1 -> { // Глитч: резкие переключения поз
                long k = (long) Math.floor(t * 9);
                m.rightArm.xRot = (float) (rnd(k) * 2.2);
                m.rightArm.zRot = (float) (0.4 + Math.abs(rnd(k + 1)) * 1.2);
                m.leftArm.xRot = (float) (rnd(k + 2) * 2.2);
                m.leftArm.zRot = (float) (-0.4 - Math.abs(rnd(k + 3)) * 1.2);
                m.head.yRot = (float) (rnd(k + 4) * 0.8);
                m.head.zRot = (float) (rnd(k + 5) * 0.4);
                m.body.yRot = (float) (rnd(k + 6) * 0.4);
                m.rightLeg.xRot = (float) (rnd(k + 7) * 0.8);
                m.leftLeg.xRot = (float) (rnd(k + 8) * 0.8);
            }
            case 2 -> { // Dai Dai: качание бёдер и руки вверх по диагонали
                s = Math.sin(t * 6);
                m.rightArm.xRot = (float) (-2.5 + s * 0.2);
                m.rightArm.zRot = (float) (0.3 + s * 0.5);
                m.leftArm.xRot = (float) (-2.5 - s * 0.2);
                m.leftArm.zRot = (float) (-0.3 + s * 0.5);
                m.body.yRot = (float) (s * 0.3);
                m.rightLeg.xRot = (float) (s * 0.5);
                m.leftLeg.xRot = (float) (-s * 0.5);
                bob(m, Math.abs(Math.sin(t * 6)) * 1.0);
            }
            case 3 -> { // Горилла: приседание и удары по груди
                s = Math.sin(t * 7);
                m.body.xRot = 0.45f;
                m.head.xRot = -0.25f;
                m.rightArm.xRot = (float) (-1.3 + Math.max(0, s) * 0.5);
                m.leftArm.xRot = (float) (-1.3 + Math.max(0, -s) * 0.5);
                m.rightArm.zRot = 0.3f;
                m.leftArm.zRot = -0.3f;
                m.rightLeg.xRot = -0.5f;
                m.leftLeg.xRot = -0.5f;
                m.rightLeg.zRot = 0.3f;
                m.leftLeg.zRot = -0.3f;
                bob(m, 2.0 - Math.abs(s) * 0.6);
            }
            case 4 -> { // Espresso: руки вверх, дрожь и покачивание
                s = Math.sin(t * 4);
                double sh = Math.sin(t * 20) * 0.12;
                m.rightArm.xRot = (float) (-2.8 + sh);
                m.rightArm.zRot = (float) (0.35 + sh);
                m.leftArm.xRot = (float) (-2.8 - sh);
                m.leftArm.zRot = (float) (-0.35 - sh);
                m.body.yRot = (float) (s * 0.35);
                m.head.yRot = (float) (-s * 0.35);
                m.rightLeg.xRot = (float) (s * 0.25);
                m.leftLeg.xRot = (float) (-s * 0.25);
            }
            case 5 -> { // Флосс: обе руки машут в одну сторону, бёдра в другую
                s = Math.sin(t * 8);
                m.rightArm.xRot = -0.3f;
                m.leftArm.xRot = -0.3f;
                m.rightArm.zRot = (float) (s * 0.9);
                m.leftArm.zRot = (float) (s * 0.9);
                m.body.zRot = (float) (-s * 0.2);
                m.rightLeg.zRot = (float) (s * 0.25);
                m.leftLeg.zRot = (float) (s * 0.25);
            }
            case 6 -> { // Робот: чёткие повороты раз в полсекунды
                int q = (int) (Math.floor(t * 2) % 4);
                m.rightArm.xRot = q % 2 == 0 ? -1.57f : 0f;
                m.leftArm.xRot = q % 2 == 0 ? 0f : -1.57f;
                m.rightArm.zRot = 0.1f;
                m.leftArm.zRot = -0.1f;
                m.head.yRot = q < 2 ? 0.8f : -0.8f;
                m.body.yRot = q < 2 ? 0.2f : -0.2f;
            }
            case 7 -> { // Волна: поднятая рука машет
                s = Math.sin(t * 8);
                m.rightArm.zRot = 2.5f;
                m.rightArm.xRot = (float) (s * 0.35);
                m.head.zRot = (float) (s * 0.08);
            }
            case 8 -> { // Диско: рука вверх-вниз по диагонали
                boolean up = Math.sin(t * 4) > 0;
                m.rightArm.xRot = -1.3f;
                m.rightArm.zRot = up ? 2.4f : 0.5f;
                m.leftArm.xRot = 0f;
                m.leftArm.zRot = -0.2f;
                m.body.zRot = (float) (Math.sin(t * 4) * 0.1);
                m.rightLeg.xRot = (float) (Math.sin(t * 4) * 0.3);
                m.leftLeg.xRot = (float) (-Math.sin(t * 4) * 0.3);
            }
            case 9 -> { // Бег на месте
                s = Math.sin(t * 12);
                m.rightLeg.xRot = (float) (s * 1.2);
                m.leftLeg.xRot = (float) (-s * 1.2);
                m.rightArm.xRot = (float) (-s * 1.0);
                m.leftArm.xRot = (float) (s * 1.0);
                bob(m, Math.abs(s) * 1.0);
            }
            case 10 -> { // Победа: руки вверх и подпрыгивание
                m.rightArm.xRot = -3.0f;
                m.leftArm.xRot = -3.0f;
                m.rightArm.zRot = 0.4f;
                m.leftArm.zRot = -0.4f;
                m.head.xRot = -0.2f;
                bob(m, Math.abs(Math.sin(t * 5)) * 2.5);
            }
            default -> { // Праздничный прыжок: руки по очереди вверх
                s = Math.sin(t * 6);
                m.rightArm.xRot = (float) (s > 0 ? -3.0 : 0.0);
                m.leftArm.xRot = (float) (s > 0 ? 0.0 : -3.0);
                m.rightArm.zRot = 0.3f;
                m.leftArm.zRot = -0.3f;
                m.rightLeg.xRot = (float) (s * 0.5);
                m.leftLeg.xRot = (float) (-s * 0.5);
                bob(m, Math.abs(s) * 2.0);
            }
        }
    }
}
