package com.example.vietshare.ui.postdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp

@Composable
fun ReactionPopup(
    onReactionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reactions = listOf("❤️", "😂", "😮", "😢", "😡")

    Row(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        reactions.forEach { emoji ->
            Text(
                text = emoji,
                modifier = Modifier
                    .clickable { onReactionSelected(emoji) }
                    .padding(4.dp),
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}
