package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.Technique

@Composable
fun ColorDot(hex: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(12.dp)
            .background(parseColor(hex), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

/** A technique's tags, in the order the categories are configured. */
@Composable
fun TagList(technique: Technique, categories: List<Category>, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        categories.forEach { category ->
            technique.tags[category.name].orEmpty().forEach { value ->
                Tag(value, category.colors[value])
            }
        }
        technique.keywords.forEach { Tag("#$it", color = null) }
    }
}

@Composable
private fun Tag(label: String, color: String?) {
    Surface(
        modifier = Modifier.padding(vertical = 3.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (color != null) ColorDot(color)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
