package io.github.ezio4518.questline.core.model

/** The pages for a new user. */
enum class Intro {
    /** Nobody looked yet whether this user is new. */
    UNKNOWN,
    OPEN,
    DONE
}

/** One page each, in this order. */
enum class IntroStep {
    WELCOME,
    TIERS,
    PANEL,
    PUSHES,
    RHYTHM,

    /** What the phone has to allow. */
    PHONE,
    FIRST_TASK
}
