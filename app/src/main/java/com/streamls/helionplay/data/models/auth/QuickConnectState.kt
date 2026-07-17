package com.streamls.helionplay.data.models.auth

data class QuickConnectState(
    val code: String,
    val secret: String,
    val authenticated: Boolean = false,
)
