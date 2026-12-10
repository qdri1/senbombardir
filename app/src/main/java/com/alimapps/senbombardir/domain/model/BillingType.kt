package com.alimapps.senbombardir.domain.model

enum class BillingType {
    Limited,
    Subscribe,
    Lifetime,
    OneDay;

    val isPremium: Boolean
        get() = this != Limited
}