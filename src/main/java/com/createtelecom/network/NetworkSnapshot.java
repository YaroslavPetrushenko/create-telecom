package com.createtelecom.network;

import net.minecraft.core.GlobalPos;

import java.util.List;

/** Immutable result of a provider network inspection. */
public record NetworkSnapshot(Code code, List<GlobalPos> servers, double load, double capacity) {
    public enum Code {
        ONLINE("network.createtelecom.online"),
        NO_MAIN_TOWER("network.createtelecom.no_main_tower"),
        MAIN_TOWER_UNAVAILABLE("network.createtelecom.main_tower_unavailable"),
        NO_SERVERS("network.createtelecom.no_servers"),
        SERVER_DISCONNECTED("network.createtelecom.server_disconnected"),
        SERVER_UNLOADED("network.createtelecom.server_unloaded"),
        SERVER_FAULTED("network.createtelecom.server_faulted"),
        SERVER_OFFLINE("network.createtelecom.server_offline"),
        MAIN_TOWER_STOPPED("network.createtelecom.main_tower_stopped"),
        OVERLOADED("network.createtelecom.overloaded");

        private final String translationKey;

        Code(String translationKey) {
            this.translationKey = translationKey;
        }

        public String translationKey() {
            return translationKey;
        }
    }

    public NetworkSnapshot(Code code, List<GlobalPos> servers) {
        this(code, servers, 0.0D, 0.0D);
    }

    public boolean isOnline() {
        return code == Code.ONLINE || code == Code.OVERLOADED;
    }

    public boolean isOverloaded() {
        return code == Code.OVERLOADED;
    }

    public double loadRatio() {
        return capacity <= 0.0D ? 0.0D : load / capacity;
    }

    public static NetworkSnapshot down(Code code) {
        return new NetworkSnapshot(code, List.of(), 0.0D, 0.0D);
    }
}
