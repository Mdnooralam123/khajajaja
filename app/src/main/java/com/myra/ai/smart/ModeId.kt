package com.myra.ai.smart

enum class ModeId(val label: String) {
    DRIVING("Driving Mode"),
    SLEEP("Sleep Mode"),
    WORK("Work Mode"),
    GAME("Game Mode");

    companion object {
        fun fromName(name: String?): ModeId? = entries.firstOrNull { it.name == name }
    }
}
