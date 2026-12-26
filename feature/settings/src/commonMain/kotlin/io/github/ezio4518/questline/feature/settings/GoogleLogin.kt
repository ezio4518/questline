package io.github.ezio4518.questline.feature.settings

sealed interface GoogleAnswer {
    /**
     * Google says who the user is.
     *
     * @property nonce what the token was made for, so that nobody can use it a second time.
     */
    class Proof(val idToken: String, val nonce: String) : GoogleAnswer

    data object Cancelled : GoogleAnswer

    /** Google Play services or a Google account is missing. */
    data object Unavailable : GoogleAnswer

    data object Failed : GoogleAnswer
}

/** Lets the user choose a Google account. */
fun interface GoogleLogin {
    suspend fun ask(): GoogleAnswer
}
