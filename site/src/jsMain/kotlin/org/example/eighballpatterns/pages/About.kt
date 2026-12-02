package org.example.eighballpatterns.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.foundation.layout.Row
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.attrsModifier
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.navigation.BasePath
import com.varabyte.kobweb.silk.components.graphics.Image
import com.varabyte.kobweb.silk.components.layout.SimpleGrid
import com.varabyte.kobweb.silk.components.layout.numColumns
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.components.text.SpanText
import kotlinx.browser.document
import org.example.eighballpatterns.components.reels.ensureEightBallReelsStyles
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Page("/about")
@Composable
fun AboutPage() {
    DisposableEffect(Unit) {
        ensureEightBallReelsStyles()
        if (document.getElementById("guess-the-shot-about-styles") == null) {
            val style = document.createElement("style")
            style.id = "guess-the-shot-about-styles"
            style.textContent = aboutStyles
            document.head?.appendChild(style)
        }
        val description = document.querySelector("meta[name='description']")
        document.title = "About & How to Play | Guess the Shot"
        description?.setAttribute("content", "Discover Guess the Shot: interactive pool pattern training with real match footage. Compare your choices with strong, experienced players—not a single right answer.")
        onDispose {
            // A direct visit starts with About metadata already present in the exported HTML.
            // Restore the app's defaults, not that initial page-specific snapshot.
            document.title = "Guess the Shot | Pool Pattern Training & Shot Prediction"
            description?.setAttribute("content", "Practice 8-ball, 9-ball and 10-ball pattern play. Predict the expert’s next shot, then watch the video to see what happens.")
        }
    }

    Column(Modifier.attrsModifier { classes("eight-ball-app", "about-page") }, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.attrsModifier { classes("about-header") }, verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.gap(9.px), verticalAlignment = Alignment.CenterVertically) {
                Image(BasePath.prependTo("/images/guess-the-shot-icon.png"), "", Modifier.width(28.px).height(28.px))
                SpanText("Guess the Shot", Modifier.attrsModifier { classes("about-brand") })
            }
            Link(path = BasePath.prependTo("/"), text = "Back to play", modifier = Modifier.attrsModifier { classes("about-back") })
        }
        Column(Modifier.attrsModifier { classes("about-content"); attr("role", "main"); attr("aria-labelledby", "about-title") }) {
            Column(Modifier.attrsModifier { classes("about-intro") }) {
                SpanText("About & how it works", Modifier.attrsModifier { classes("reel-eyebrow") })
                H1(attrs = { id("about-title") }) { Text("Read the table.\nTrust your instincts.") }
                P(attrs = { classes("about-lead") }) {
                    Text("Make your call. Then compare it with a strong, experienced player.")
                }
                P {
                    Text("Guess the Shot is an interactive pool-training game built around real match footage. Practise pattern play, shot selection and cue-ball positioning by studying the layout, making a prediction and watching what actually happens.")
                }
            }

            Column(Modifier.attrsModifier { classes("about-section"); attr("aria-labelledby", "about-how") }) {
                H2(attrs = { id("about-how") }) { Text("One layout. Your next move.") }
                SimpleGrid(numColumns(1), Modifier.attrsModifier { classes("about-steps") }) {
                    AboutStep("01", "Read the table", "Look at the layout and the player’s situation. Take a moment to decide what you would do.")
                    AboutStep("02", "Make your prediction", "In 8-ball, pick the next ball. In 9-ball, choose the quarter where you expect the cue ball to finish.")
                    AboutStep("03", "Watch and compare", "Reveal the real shot. Did the player see the same pattern or choose a different way through?")
                }
            }

            Column(Modifier.attrsModifier { classes("about-perspective"); attr("aria-labelledby", "about-choice") }) {
                SpanText("A comparison, not a verdict", Modifier.attrsModifier { classes("reel-eyebrow") })
                H2(attrs = { id("about-choice") }) { Text("A different choice can still be a good choice.") }
                P {
                    Text("You are comparing your decisions with players who are very strong, have a great deal of experience, or both. Their shot is a useful reference—not necessarily the only sensible option.")
                }
                P {
                    Text("The score tells you whether you predicted the player’s choice. It does not prove that every other choice was wrong. Use a different answer as a reason to look again, compare ideas and think about how you would approach the table.")
                }
            }

            Column(Modifier.attrsModifier { classes("about-section", "about-practice") }) {
                H2 { Text("A few shots. A fresh perspective.") }
                P {
                    Text("Browse at your own pace, choose a player to study, or open the daily challenge from the trophy in the header. The aim is to make watching active: decide first, then learn from the comparison.")
                }
                Row(Modifier.attrsModifier { classes("about-actions") }) {
                    Link(path = BasePath.prependTo("/"), text = "Start predicting", modifier = Modifier.attrsModifier { classes("about-primary") })
                    Link(path = BasePath.prependTo("/players"), text = "Choose a player", modifier = Modifier.attrsModifier { classes("about-secondary") })
                }
            }

            Column(Modifier.attrsModifier { classes("about-credits") }) {
                H2 { Text("Real players. Real match moments.") }
                P {
                    Text("The challenges use curated moments from actual matches. Original broadcast links appear with the revealed shots where available, and player-photo credits are listed under More details on the player introductions.")
                }
                SpanText("Guess the Shot · guesstheshot.com", Modifier.attrsModifier { classes("about-signoff") })
            }
        }
    }
}

@Composable
private fun AboutStep(number: String, title: String, description: String) {
    Column(Modifier.attrsModifier { classes("about-step") }) {
        SpanText(number, Modifier.attrsModifier { classes("about-step-number"); attr("aria-hidden", "true") })
        H3 { Text(title) }
        P { Text(description) }
    }
}

// A normal scrolling document, not a snap reel; reuse the reel palette and typography.
private val aboutStyles = """
    .about-page { min-height: 100dvh; box-sizing: border-box; background: radial-gradient(ellipse at 50% 0%, #254d3640, transparent 48%), #080f0c; }
    .about-header { width: min(100%, 760px); justify-content: space-between; box-sizing: border-box; padding: 18px 32px;
      border-bottom: 1px solid #ffffff0c; gap: 16px; }
    .about-brand { font-size: .9rem; font-weight: 750; letter-spacing: -.025em; }
    .about-back.about-back { display: inline-flex; align-items: center; min-height: 40px; padding: 0 12px;
      border: 1px solid #ffffff18; border-radius: 12px; color: #c0d2c7; font-size: .78rem; text-decoration: none; white-space: nowrap; }
    .about-back.about-back:hover { background: #ffffff08; color: #edf6f0; }
    .about-content { width: min(100%, 760px); box-sizing: border-box; padding: 56px 32px 36px; gap: 40px; }
    .about-content h1, .about-content h2, .about-content h3, .about-content p { margin: 0; }
    .about-content h1 { font-size: clamp(2.25rem, 6vw, 3.25rem); font-weight: 750; letter-spacing: -.055em; line-height: 1.06; white-space: pre-line; text-wrap: balance; }
    .about-content h2 { font-size: 1.35rem; letter-spacing: -.035em; line-height: 1.25; font-weight: 700; text-wrap: balance; }
    .about-content p { font-size: .94rem; line-height: 1.75; color: #a9beb1; max-width: 66ch; }
    .about-intro { gap: 20px; }
    .about-content .about-lead { font-size: 1.13rem; line-height: 1.5; color: #d5e9dc; max-width: 40ch; text-wrap: balance; }
    .about-section { gap: 20px; }
    .about-steps.about-steps { width: 100%; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
    .about-step { min-width: 0; padding: 20px 18px; box-sizing: border-box; gap: 12px; border: 1px solid #ffffff10; border-radius: 16px; background: #ffffff02; }
    .about-step-number { color: #94c9b5; font-size: .75rem; font-weight: 650; letter-spacing: .08em; }
    .about-step h3 { font-size: .94rem; line-height: 1.3; font-weight: 700; letter-spacing: -.02em; }
    .about-step p { font-size: .83rem; line-height: 1.65; }
    .about-perspective { padding: 28px; box-sizing: border-box; gap: 16px; border: 1px solid #ade7cb2b; border-radius: 20px;
      background: linear-gradient(135deg, #173226, #102019); }
    .about-perspective h2 { max-width: 29ch; font-size: 1.65rem; }
    .about-perspective p { color: #bed3c5; }
    .about-actions { gap: 12px; flex-wrap: wrap; }
    .about-primary.about-primary, .about-secondary.about-secondary { display: inline-flex; justify-content: center; align-items: center; box-sizing: border-box;
      min-height: 46px; padding: 12px 18px; font-size: .85rem; font-weight: 650; border-radius: 12px; text-decoration: none; }
    .about-primary.about-primary { background: #b0e6ca; color: #0b2618; border: 1px solid #c7f6dd55; }
    .about-primary.about-primary:hover { background: #c5f2da; }
    .about-secondary.about-secondary { background: #ffffff04; border: 1px solid #ffffff18; color: #c0d2c7; }
    .about-secondary.about-secondary:hover { background: #ffffff0b; }
    .about-credits { padding-top: 28px; border-top: 1px solid #ffffff10; gap: 12px; }
    .about-credits h2 { font-size: 1rem; }
    .about-credits p { font-size: .82rem; color: #95aea1; }
    .about-signoff { margin-top: 10px; font-size: .72rem; color: #829b8d; }
    @media (max-width: 560px) {
      .about-header { padding: 12px 20px; }
      .about-content { padding: 36px 20px 28px; gap: 32px; }
      .about-steps.about-steps { grid-template-columns: minmax(0, 1fr); gap: 10px; }
      .about-step { padding: 18px; gap: 8px; }
      .about-perspective { padding: 22px; }
      .about-perspective h2 { font-size: 1.45rem; }
    }
    @media (max-width: 350px) {
      .about-header { padding-left: 16px; padding-right: 16px; gap: 10px; }
      .about-content { padding-left: 16px; padding-right: 16px; }
      .about-brand { font-size: .82rem; }
      .about-perspective { padding: 18px; }
    }
""".trimIndent()
