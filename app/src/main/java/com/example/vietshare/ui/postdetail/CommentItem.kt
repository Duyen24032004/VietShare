//package com.example.vietshare.ui.postdetail
//
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.Text
//import androidx.compose.runtime.Composable
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.unit.dp
//import com.example.vietshare.domain.model.CommentWithUser
//
//@Composable
//fun CommentItem(item: CommentWithUser) {
//    Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)) {
//        Text(
//            text = item.user.displayName.ifEmpty { item.user.username },
//            style = MaterialTheme.typography.titleSmall,
//            fontWeight = FontWeight.Bold
//        )
//        Spacer(modifier = Modifier.height(4.dp))
//        Text(
//            text = item.comment.content,
//            style = MaterialTheme.typography.bodyMedium
//        )
//    }
//}

//package com.example.vietshare.ui.postdetail
//
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.Text
//import androidx.compose.runtime.Composable
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.unit.dp
//import com.example.vietshare.domain.model.CommentWithUser
//
//@Composable
//fun CommentItem(item: CommentWithUser) {
//    Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)) {
//        Text(
//            text = item.user.displayName.ifEmpty { item.user.username },
//            style = MaterialTheme.typography.titleSmall,
//            fontWeight = FontWeight.Bold
//        )
//        Spacer(modifier = Modifier.height(4.dp))
//        Text(
//            text = item.comment.content,
//            style = MaterialTheme.typography.bodyMedium
//        )
//    }
//
//}

package com.example.vietshare.ui.postdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.vietshare.domain.model.CommentWithUser

@Composable
fun CommentItem(
    item: CommentWithUser,
    onReactionSelected: (String) -> Unit = {}
) {
    var showReactions by remember { mutableStateOf(false) }
    var selectedReaction by remember { mutableStateOf<String?>(null) }

    // Dùng Box để popup nổi lên trên phần còn lại
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 16.dp)
        ) {
            // Tên người dùng
            Text(
                text = item.user.displayName.ifEmpty { item.user.username },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Nội dung bình luận
            Text(
                text = item.comment.content,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Hàng nút cảm xúc
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Nút biểu tượng cảm xúc (icon hoặc emoji đã chọn)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showReactions = !showReactions }
                        .padding(6.dp)
                ) {
                    if (selectedReaction != null) {
                        Text(selectedReaction!!, style = MaterialTheme.typography.titleMedium)
                    } else {
                        Icon(
                            imageVector = Icons.Default.FavoriteBorder,
                            contentDescription = "React",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Text "Thả cảm xúc"
                Text(
                    text = "Thả cảm xúc",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.clickable { showReactions = !showReactions }
                )
            }
        }

        // Popup cảm xúc (hiện khi showReactions = true)
        if (showReactions) {
            ReactionPopup(
                onReactionSelected = { emoji ->
                    selectedReaction = emoji
                    showReactions = false
                    onReactionSelected(emoji) // Gửi callback
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 40.dp, top = 4.dp)
                    .zIndex(2f) // 👈 đảm bảo popup nổi lên
            )
        }
    }
}

