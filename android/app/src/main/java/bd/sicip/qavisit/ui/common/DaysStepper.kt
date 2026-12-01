// day count for a same-day (D / E) visit that took several commuted days. min 1, no max.
package bd.sicip.qavisit.ui.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun DaysStepper(days: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("Days", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange(days - 1) }, enabled = days > 1) {
            Icon(Icons.Filled.Remove, contentDescription = "One day less")
        }
        Text(days.toString(), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = { onChange(days + 1) }) {
            Icon(Icons.Filled.Add, contentDescription = "One day more")
        }
    }
}
