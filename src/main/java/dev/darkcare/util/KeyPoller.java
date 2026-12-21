package dev.darkcare.util;

import dev.darkcare.Compat;

import java.util.HashMap;
import java.util.Map;

/** Определяет момент нажатия клавиши (переход "отпущена -> нажата") для биндов модулей и макросов. */
public final class KeyPoller {
    private static final Map<Integer, int[]> STATE = new HashMap<>();
    private static int tickId;

    private KeyPoller() {
    }

    public static void beginTick() {
        tickId++;
    }

    /** true ровно один тик при нажатии клавиши. Безопасно вызывать несколько раз за тик для одной клавиши. */
    public static boolean edge(int key) {
        if (key < 0) {
            return false;
        }
        int[] s = STATE.computeIfAbsent(key, k -> new int[]{-1, 0, 0});
        if (s[0] != tickId) {
            boolean down = Compat.keyDown(key);
            s[2] = down && s[1] == 0 ? 1 : 0;
            s[1] = down ? 1 : 0;
            s[0] = tickId;
        }
        return s[2] == 1;
    }
}
