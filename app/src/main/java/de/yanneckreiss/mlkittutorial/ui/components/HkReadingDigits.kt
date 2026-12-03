package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/** How a digit box looks (design system › OCR digits). */
enum class DigitLook { Normal, Unsure, Editing, Edited }

/** hk.css `.digits > span`: 38 × 54, 8 px corners, Mono 500 28. */
private val DigitShape = RoundedCornerShape(8.dp)

/**
 * The scanner's result, one box per digit (design system › OCR digits `ReadingDigits`).
 * A digit the scanner isn't sure about gets an amber outline and a "?"; tap a digit to change
 * just that one. With [scanning], the boxes shimmer in the shape of [digits].
 */
@Composable
fun HkReadingDigits(
    digits: List<Char>,
    look: (Int) -> DigitLook,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scanning: Boolean = false,
) {
    val c = HkTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
        digits.forEachIndexed { i, ch ->
            if (ch == '.') {
                Box(Modifier.width(12.dp).height(54.dp), contentAlignment = Alignment.BottomCenter) {
                    Text(".", style = HkTheme.type.numberLarge.copy(fontSize = 28.sp), color = c.text)
                }
                return@forEachIndexed
            }
            val l = if (scanning) DigitLook.Normal else look(i)
            val border = when (l) {
                DigitLook.Unsure -> Modifier.border(2.dp, c.elec, DigitShape)
                DigitLook.Editing -> Modifier.border(3.dp, c.primarySoft, DigitShape).padding(1.dp).border(2.dp, c.text, DigitShape)
                DigitLook.Edited -> Modifier.border(1.dp, c.success, DigitShape)
                DigitLook.Normal -> Modifier.border(1.dp, c.line, DigitShape)
            }
            Box {
                Box(
                    Modifier
                        .size(38.dp, 54.dp)
                        .clip(DigitShape)
                        .then(
                            if (scanning) Modifier.hkSkeleton(DigitShape)
                            else Modifier.background(if (l == DigitLook.Unsure) c.elecSoft else c.surface)
                        )
                        .then(border)
                        .then(
                            if (scanning) Modifier
                            else Modifier
                                .clickable(role = Role.Button) { onTap(i) }
                                .semantics {
                                    contentDescription = "Digit ${i + 1}, $ch" + when (l) {
                                        DigitLook.Unsure -> ", not sure"
                                        DigitLook.Edited -> ", changed"
                                        DigitLook.Editing -> ", choose a number"
                                        DigitLook.Normal -> ""
                                    }
                                }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!scanning) {
                        Text(
                            ch.toString(),
                            style = HkTheme.type.numberLarge.copy(fontSize = 28.sp),
                            color = when (l) {
                                DigitLook.Unsure -> c.elec
                                DigitLook.Edited -> c.success
                                else -> c.text
                            },
                        )
                    }
                }
                if (l == DigitLook.Unsure) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 6.dp, y = (-8).dp)
                            .size(16.dp)
                            .background(c.elec, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("?", color = c.surface, fontSize = 11.sp, fontWeight = FontWeight.Bold, style = HkTheme.type.caption)
                    }
                }
            }
        }
    }
}

/** One row of 0–9 to change the digit being edited (prototype `.numpad`). */
@Composable
fun HkDigitPad(onDigit: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = HkTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0).forEach { n ->
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(DigitShape)
                    .background(c.surface)
                    .border(1.dp, c.line, DigitShape)
                    .clickable(role = Role.Button) { onDigit(n) },
                contentAlignment = Alignment.Center,
            ) {
                Text(n.toString(), style = HkTheme.type.numberMedium.copy(fontSize = 15.sp), color = c.text)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360)
@Composable
private fun HkReadingDigitsPreview() {
    val d = "3745.6".toList()
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HkReadingDigits(d, { DigitLook.Normal }, {}, scanning = true)
            HkReadingDigits(d, { if (it == 2) DigitLook.Unsure else DigitLook.Normal }, {})
            HkReadingDigits(d, { when (it) { 2 -> DigitLook.Editing; 5 -> DigitLook.Edited; else -> DigitLook.Normal } }, {})
            HkDigitPad({})
        }
    }
}
