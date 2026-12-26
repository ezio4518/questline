package io.github.ezio4518.questline.feature.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.words.CalendarTexts
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.feature.components.OfferCard

/** What Today can tell a new user about, one at a time and in this order. */
enum class Offer { PANEL, CALENDAR }

/** Null once the user has answered all of them. */
val AppSettings.offer: Offer?
    get() = when {
        panel.isOffered && !panel.isOn -> Offer.PANEL
        calendar.isOffered && !calendar.isOn -> Offer.CALENDAR
        else -> null
    }

@Composable
internal fun OfferCard(offer: Offer, onAnswer: (Boolean) -> Unit, modifier: Modifier = Modifier) =
    when (offer) {
        Offer.PANEL -> OfferCard(
            title = PanelTexts.OFFER,
            detail = PanelTexts.OFFER_DETAIL,
            accept = PanelTexts.TURN_ON,
            decline = PanelTexts.NOT_NOW,
            onAnswer = onAnswer,
            modifier = modifier
        )

        Offer.CALENDAR -> OfferCard(
            title = CalendarTexts.OFFER,
            detail = CalendarTexts.OFFER_DETAIL,
            accept = CalendarTexts.CONNECT,
            decline = PanelTexts.NOT_NOW,
            onAnswer = onAnswer,
            modifier = modifier
        )
    }
