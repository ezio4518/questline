package io.github.ezio4518.questline.feature.settings

/** What the user can do with the account. */
class AccountActions(
    val onSignIn: () -> Unit = {},
    val onBackUp: () -> Unit = {},
    val onSignOut: (removeTasks: Boolean) -> Unit = {},
    val onDelete: () -> Unit = {}
)
