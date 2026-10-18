// status pill: rounded chip in LocalStatusColors tones (DESIGN.md "derived state only").
// source text stays sentence case; shown uppercase like SectionLabel (user kept the v1.24 look).
package bd.sicip.qavisit.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import bd.sicip.qavisit.ui.theme.StatusPair

@Composable
fun StatusPill(text: String, colors: StatusPair, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = colors.ink,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .background(colors.bg, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}
