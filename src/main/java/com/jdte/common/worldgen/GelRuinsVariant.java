package com.jdte.common.worldgen;

import net.minecraft.util.StringRepresentable;

public enum GelRuinsVariant implements StringRepresentable {
    OVERWORLD("overworld", 55, 85), NETHER("nether", 25, 60), END("end", 35, 70);

    public static final net.minecraft.util.StringRepresentable.EnumCodec<GelRuinsVariant> CODEC = StringRepresentable.fromEnum(GelRuinsVariant::values);
    private final String name;
    private final int fullFarm;
    private final int anyFarm;

    GelRuinsVariant(String name, int fullFarm, int anyFarm) {
        this.name = name;
        this.fullFarm = fullFarm;
        this.anyFarm = anyFarm;
    }

    @Override public String getSerializedName() { return name; }

    public int farmSize(int roll) {
        return roll < fullFarm ? 64 : roll < anyFarm ? 16 : 0;
    }
}
