package com.example.vietshare.domain.repository

import android.net.Uri
import com.example.vietshare.data.model.Comment
import com.example.vietshare.data.model.MediaInfo
import com.example.vietshare.data.model.Post
import com.example.vietshare.data.model.Reply
import kotlinx.coroutines.flow.Flow

interface PostRepository {
    fun getPosts(userId: String): Flow<List<Post>>
    fun getFeedPosts(userIds: List<String>): Flow<List<Post>>
    fun getPost(postId: String): Flow<Post?>
    fun getComments(postId: String): Flow<List<Comment>>

    suspend fun createPost(post: Post): Result<Unit>
    suspend fun uploadPostImage(imageUri: Uri, postId: String): Result<MediaInfo>
    suspend fun likePost(postId: String, userId: String): Result<Unit>
    suspend fun unlikePost(postId: String, userId: String): Result<Unit>
    suspend fun addComment(comment: Comment): Result<Unit>
    //🆕 Cảm xúc và phản hồi
    suspend fun reactToComment(commentId: String, userId: String): Result<Unit>
    suspend fun unreactToComment(commentId: String, userId: String): Result<Unit>
    suspend fun addReplyToComment(commentId: String, reply: Reply): Result<Unit>
    suspend fun updateCommentReaction(comment: Comment)
    suspend fun toggleCommentReaction(commentId: String, userId: String, emoji: String)


    // Functions for deletion
    suspend fun deletePost(postId: String): Result<Unit>
    suspend fun deletePostImage(publicId: String): Result<Unit> // New
    suspend fun deleteCommentsByPostId(postId: String): Result<Unit> // New
    interface PostRepository {

        suspend fun addReplyToComment(commentId: String, reply: Reply): Result<Unit>

    }

}
