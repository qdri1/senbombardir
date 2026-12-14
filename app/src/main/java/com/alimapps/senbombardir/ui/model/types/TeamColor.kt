package com.alimapps.senbombardir.ui.model.types

enum class TeamColor(val hexColor: String) {
    Red(hexColor = "#EC7063"),
    Blue(hexColor = "#3F51B5"),
    Green(hexColor = "#4CAF50"),
    Orange(hexColor = "#FF9800"),
    Yellow(hexColor = "#FFEB3B"),
    Purple(hexColor = "#9C27B0"),
    Brown(hexColor = "#795548"),
    Grey(hexColor = "#9E9E9E"),
    Black(hexColor = "#000000"),
    White(hexColor = "#FFFFFF"),
    Pink(hexColor = "#E91E63"),
    Cyan(hexColor = "#00BCD4"),
    LightGreen(hexColor = "#8BC34A"),
    ;

    companion object {

        fun getTeamColor(
            hexColor: String,
            default: TeamColor = Red,
        ): TeamColor = entries.find { it.hexColor == hexColor } ?: default
    }
}
