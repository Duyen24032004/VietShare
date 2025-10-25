//package com.example.vietshare.data.model
//
//import com.google.firebase.Timestamp
//
//data class Comment(
//    val commentId: String = "",
//    val postId: String = "",
//    val senderId: String = "", // FIX: Ensure the field is named senderId
//    val content: String = "",
//    val timestamp: Timestamp? = null
//)

package com.example.vietshare.data.model

import com.google.firebase.Timestamp

data class Comment(
    val commentId: String = "",
    val postId: String = "",
    val senderId: String = "",
    val content: String = "",
    val timestamp: Timestamp? = null,


    val parentCommentId: String? = null, // 🆕 dùng cho reply
    val reactions: List<String> = emptyList(), // 🆕 danh sách userId đã thả cảm xúc
    val replies: List<Reply> = emptyList(),// 🆕 danh sách phản hồi con
    val likes: List<String> = emptyList()
)
data class Reply(
    val replyId: String = "",
    val commentId: String = "",
    val senderId: String = "",
    val content: String = "",
    val timestamp: Timestamp? = null,
    val likes: List<String> = emptyList()
)
