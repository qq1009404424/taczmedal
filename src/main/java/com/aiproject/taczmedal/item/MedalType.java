package com.aiproject.taczmedal.item;

public enum MedalType {
    PISTOL("pistol"),
    RIFLE("rifle"),
    SHOTGUN("shotgun"),
    SNIPER("sniper"),
    SMG("smg"),
    LMG("lmg"),
    LAUNCHER("launcher");

    private final String typeId;

    MedalType(String typeId) {
        this.typeId = typeId;
    }

    /** TACZ gun data type string, also used as the TAA damage attribute suffix. */
    public String getTypeId() {
        return typeId;
    }

    public String getItemId() {
        return "medal_" + typeId;
    }

    public static MedalType fromGunType(String gunType) {
        if (gunType == null) {
            return null;
        }
        for (MedalType type : values()) {
            if (type.typeId.equals(gunType)) {
                return type;
            }
        }
        return null;
    }
}
