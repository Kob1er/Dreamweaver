package com.dreamweaver.client;

/** Копия состояния на клиенте, только для отображения. */
public final class ClientDreamState {
    private static float clarity = 100.0f;

    public static float getClarity() {
        return clarity;
    }

    static void setClarity(float value) {
        clarity = value;
    }

    static void reset() {
        clarity = 100.0f;
    }

    private ClientDreamState() {
    }
}
