package com.littttlenoob.foodwar.util.tag;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public enum Faction {
    PLANT(0),
    NEUTRAL(1),
    ZOMBIE(2);

    private final int id;

    Faction(int id) {
        this.id = id;
    }

    public int id() {
        return this.id;
    }

    public static Faction faction(int id) {
        for (Faction faction : values()) {
            if (faction.id == id) {
                return faction;
            }
        }
        return NEUTRAL;
    }

    public static final Codec<Faction> CODEC =
            Codec.INT.xmap(Faction::faction, Faction::id);
}
