package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Three-row one-tap character rail used only by the Turkish T9 layout. */
@Composable
internal fun T9LetterRail(
    letters: String?,
    onLetter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows: List<List<String>> = if (letters.isNullOrEmpty()) {
        listOf(listOf("!", "?"), listOf("'"), listOf("~"))
    } else {
        val chars = letters.toCharArray().toList().distinct().map(Char::toString)
        val base = chars.size / 3
        val remainder = chars.size % 3
        var offset = 0
        List(3) { row ->
            val count = base + if (row < remainder) 1 else 0
            chars.subList(offset, offset + count).also { offset += count }
        }
    }

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(11.dp),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    row.forEach { character ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onLetter(character) }
                                .padding(2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = character,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat((3 - row.size).coerceAtLeast(0)) {
                        Box(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}
