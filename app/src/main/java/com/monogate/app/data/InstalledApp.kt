package com.monogate.app.data

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean
)
