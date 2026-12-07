package com.jojomod.network;

import java.util.UUID;

/** Copia local (cliente) dos dados do jogador e estado visual. Classe comum, sem codigo de cliente. */
public final class ClientState {
    public static SyncPayload sync = SyncPayload.EMPTY;
    public static int wheelIndex = 0;

    // tempo parado
    public static boolean timeStopped = false;
    public static UUID timeStopOwner = null;
    public static boolean selfFrozen = false;
    public static int timeStopTicks = 0;
    public static boolean lockSet = false;
    public static float lockYaw = 0F;
    public static float lockPitch = 0F;

    private ClientState() {}

    public static void reset() {
        sync = SyncPayload.EMPTY;
        wheelIndex = 0;
        timeStopped = false;
        timeStopOwner = null;
        selfFrozen = false;
        timeStopTicks = 0;
        lockSet = false;
    }
}
