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

    /** 优先从未拥有的启用勋章中抽取；若已集齐全部启用勋章，则从全部启用勋章中均匀抽取。 */
    public static java.util.List<MedalType> selectRandomPool(java.util.List<MedalType> enabledTypes,
                                                             java.util.Set<MedalType> ownedTypes) {
        if (ownedTypes != null && !ownedTypes.isEmpty()) {
            java.util.List<MedalType> unowned = new java.util.ArrayList<>();
            for (MedalType type : enabledTypes) {
                if (!ownedTypes.contains(type)) {
                    unowned.add(type);
                }
            }
            if (!unowned.isEmpty()) {
                return unowned;
            }
        }
        return enabledTypes;
    }
}
