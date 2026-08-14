package com.aiproject.taczmedal.quest;

public record QuestDef(String id, QuestKind kind, String nameKey, int target, String attributeId,
                       double reward, boolean enabled) {

    public QuestDef(String id, QuestKind kind, String nameKey, int target, String attributeId, double reward) {
        this(id, kind, nameKey, target, attributeId, reward, true);
    }

    public boolean isCommon() {
        return kind == QuestKind.COMMON_HIT || kind == QuestKind.COMMON_FIRE
                || kind == QuestKind.COMMON_KILL || kind == QuestKind.COMMON_RELOAD;
    }
}
