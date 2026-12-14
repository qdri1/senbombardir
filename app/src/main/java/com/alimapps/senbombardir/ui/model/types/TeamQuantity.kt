package com.alimapps.senbombardir.ui.model.types

enum class TeamQuantity(val quantity: Int) {
    Team2(quantity = 2),
    Team3(quantity = 3),
    Team4(quantity = 4),
    Team5(quantity = 5),
    Team6(quantity = 6),
    Team7(quantity = 7),
    Team8(quantity = 8),
    Team9(quantity = 9),
    Team10(quantity = 10),
    Team11(quantity = 11),
    Team12(quantity = 12),
    ;

    /** More than 4 teams is a tournament format: no auto rotation, teams are changed manually. */
    val isManual: Boolean
        get() = quantity > Team4.quantity

    companion object {

        fun getTeamQuantity(
            quantity: Int,
            default: TeamQuantity = Team3,
        ): TeamQuantity = entries.find { it.quantity == quantity } ?: default
    }
}