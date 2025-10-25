//package com.example.vietshare.data.firebase
//
//import android.net.Uri
//import android.util.Log
//import com.cloudinary.android.MediaManager
//import com.cloudinary.android.callback.ErrorInfo
//import com.cloudinary.android.callback.UploadCallback
//import com.example.vietshare.data.model.Comment
//import com.example.vietshare.data.model.MediaInfo
//import com.example.vietshare.data.model.Post
//import com.example.vietshare.domain.repository.PostRepository
//import com.google.firebase.firestore.FieldValue
//import com.google.firebase.firestore.FirebaseFirestore
//import com.google.firebase.firestore.Query
//import com.google.firebase.firestore.WriteBatch
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.channels.awaitClose
//import kotlinx.coroutines.flow.Flow
//import kotlinx.coroutines.flow.callbackFlow
//import kotlinx.coroutines.suspendCancellableCoroutine
//import kotlinx.coroutines.tasks.await
//import kotlinx.coroutines.withContext
//import java.util.*
//import javax.inject.Inject
//import kotlin.coroutines.resume
//
//class PostRepositoryImpl @Inject constructor(
//    private val firestore: FirebaseFirestore,
//    private val mediaManager: MediaManager
//) : PostRepository {
//
//    // ... (các hàm get, create, like, unlike giữ nguyên)
//
//    override fun getPosts(userId: String): Flow<List<Post>> = callbackFlow {
//        val listener = firestore.collection("Posts").whereEqualTo("userId", userId)
//            .orderBy("timestamp", Query.Direction.DESCENDING)
//            .addSnapshotListener { snapshot, error ->
//                if (error != null) {
//                    close(error)
//                    return@addSnapshotListener
//                }
//                trySend(snapshot?.toObjects(Post::class.java) ?: emptyList())
//            }
//        awaitClose { listener.remove() }
//    }
//
//    override fun getFeedPosts(userIds: List<String>): Flow<List<Post>> = callbackFlow {
//        if (userIds.isNotEmpty()) {
//            val listener = firestore.collection("Posts").whereIn("userId", userIds)
//                .orderBy("timestamp", Query.Direction.DESCENDING)
//                .addSnapshotListener { snapshot, error ->
//                    if (error != null) {
//                        close(error)
//                        return@addSnapshotListener
//                    }
//                    trySend(snapshot?.toObjects(Post::class.java) ?: emptyList())
//                }
//            awaitClose { listener.remove() }
//        } else {
//            trySend(emptyList())
//            close()
//        }
//    }
//
//    override fun getPost(postId: String): Flow<Post?> = callbackFlow {
//        val listener = firestore.collection("Posts").document(postId)
//            .addSnapshotListener { snapshot, error ->
//                if (error != null) {
//                    close(error)
//                    return@addSnapshotListener
//                }
//                trySend(snapshot?.toObject(Post::class.java))
//            }
//        awaitClose { listener.remove() }
//    }
//
//    override suspend fun createPost(post: Post): Result<Unit> = try {
//        firestore.collection("Posts").document(post.postId).set(post).await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun uploadPostImage(imageUri: Uri, postId: String): Result<MediaInfo> =
//        suspendCancellableCoroutine { continuation ->
//            val publicId = UUID.randomUUID().toString()
//            mediaManager.upload(imageUri)
//                .option("public_id", publicId)
//                .option("folder", "post_images/$postId")
//                .callback(object : UploadCallback {
//                    override fun onStart(requestId: String) {}
//                    override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {}
//                    override fun onSuccess(requestId: String, resultData: MutableMap<Any?, Any?>) {
//                        val url = resultData["secure_url"]?.toString()
//                        val returnedPublicId = resultData["public_id"]?.toString()
//
//                        if (url != null && returnedPublicId != null) {
//                            val mediaInfo = MediaInfo(url = url, publicId = returnedPublicId)
//                            continuation.resume(Result.success(mediaInfo))
//                        } else {
//                            continuation.resume(Result.failure(Exception("Upload succeeded but URL or Public ID is null")))
//                        }
//                    }
//                    override fun onError(requestId: String, error: ErrorInfo) {
//                        continuation.resume(Result.failure(Exception(error.description)))
//                    }
//                    override fun onReschedule(requestId: String, error: ErrorInfo) {}
//                }).dispatch()
//        }
//
//    override suspend fun likePost(postId: String, userId: String): Result<Unit> = try {
//        firestore.collection("Posts").document(postId)
//            .update("likes", FieldValue.arrayUnion(userId)).await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun unlikePost(postId: String, userId: String): Result<Unit> = try {
//        firestore.collection("Posts").document(postId)
//            .update("likes", FieldValue.arrayRemove(userId)).await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override fun getComments(postId: String): Flow<List<Comment>> = callbackFlow {
//        val listener = firestore.collection("Comments").whereEqualTo("postId", postId)
//            .orderBy("timestamp", Query.Direction.ASCENDING)
//            .addSnapshotListener { snapshot, error ->
//                if (error != null) {
//                    Log.e("FirestoreError", "Error getting comments", error)
//                    close(error)
//                    return@addSnapshotListener
//                }
//                trySend(snapshot?.toObjects(Comment::class.java) ?: emptyList())
//            }
//        awaitClose { listener.remove() }
//    }
//
//    override suspend fun addComment(comment: Comment): Result<Unit> = try {
//        firestore.runTransaction {
//            val newCommentRef = firestore.collection("Comments").document()
//            // Set the ID on the object before saving
//            val commentWithId = comment.copy(commentId = newCommentRef.id)
//            it.set(newCommentRef, commentWithId)
//
//            val postRef = firestore.collection("Posts").document(comment.postId)
//            it.update(postRef, "commentCount", FieldValue.increment(1))
//        }.await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun deletePost(postId: String): Result<Unit> = try {
//        firestore.collection("Posts").document(postId).delete().await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun deletePostImage(publicId: String): Result<Unit> = try {
//        withContext(Dispatchers.IO) {
//            mediaManager.getCloudinary().uploader().destroy(publicId, emptyMap<String, Any>())
//        }
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Log.w("PostRepositoryImpl", "Failed to delete image from Cloudinary: ${e.message}")
//        Result.success(Unit) // Do not treat as a fatal error
//    }
//
//    override suspend fun deleteCommentsByPostId(postId: String): Result<Unit> = try {
//        val commentsToDelete = firestore.collection("Comments")
//            .whereEqualTo("postId", postId)
//            .get()
//            .await()
//
//        if (!commentsToDelete.isEmpty) {
//            val batch: WriteBatch = firestore.batch()
//            for (document in commentsToDelete.documents) {
//                batch.delete(document.reference)
//            }
//            batch.commit().await()
//        }
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//}
//package com.example.vietshare.data.firebase
//
//import android.net.Uri
//import android.util.Log
//import com.cloudinary.android.MediaManager
//import com.cloudinary.android.callback.ErrorInfo
//import com.cloudinary.android.callback.UploadCallback
//import com.example.vietshare.data.model.Comment
//import com.example.vietshare.data.model.MediaInfo
//import com.example.vietshare.data.model.Post
//import com.example.vietshare.data.model.Reply
//import com.example.vietshare.domain.repository.PostRepository
//import com.google.firebase.firestore.FieldValue
//import com.google.firebase.firestore.FirebaseFirestore
//import com.google.firebase.firestore.Query
//import com.google.firebase.firestore.WriteBatch
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.channels.awaitClose
//import kotlinx.coroutines.flow.Flow
//import kotlinx.coroutines.flow.callbackFlow
//import kotlinx.coroutines.suspendCancellableCoroutine
//import kotlinx.coroutines.tasks.await
//import kotlinx.coroutines.withContext
//import java.util.*
//import javax.inject.Inject
//import kotlin.coroutines.resume
//
//class PostRepositoryImpl @Inject constructor(
//    private val firestore: FirebaseFirestore,
//    private val mediaManager: MediaManager
//) : PostRepository {
//
//    // ===============================
//    // POSTS
//    // ===============================
//
//    override fun getPosts(userId: String): Flow<List<Post>> = callbackFlow {
//        val listener = firestore.collection("Posts")
//            .whereEqualTo("userId", userId)
//            .orderBy("timestamp", Query.Direction.DESCENDING)
//            .addSnapshotListener { snapshot, error ->
//                if (error != null) {
//                    close(error)
//                    return@addSnapshotListener
//                }
//                trySend(snapshot?.toObjects(Post::class.java) ?: emptyList())
//            }
//        awaitClose { listener.remove() }
//    }
//
//    override fun getFeedPosts(userIds: List<String>): Flow<List<Post>> = callbackFlow {
//        if (userIds.isEmpty()) {
//            trySend(emptyList())
//            close()
//            return@callbackFlow
//        }
//        val listener = firestore.collection("Posts")
//            .whereIn("userId", userIds)
//            .orderBy("timestamp", Query.Direction.DESCENDING)
//            .addSnapshotListener { snapshot, error ->
//                if (error != null) {
//                    close(error)
//                    return@addSnapshotListener
//                }
//                trySend(snapshot?.toObjects(Post::class.java) ?: emptyList())
//            }
//        awaitClose { listener.remove() }
//    }
//
//    override fun getPost(postId: String): Flow<Post?> = callbackFlow {
//        val listener = firestore.collection("Posts").document(postId)
//            .addSnapshotListener { snapshot, error ->
//                if (error != null) {
//                    close(error)
//                    return@addSnapshotListener
//                }
//                trySend(snapshot?.toObject(Post::class.java))
//            }
//        awaitClose { listener.remove() }
//    }
//
//    override suspend fun createPost(post: Post): Result<Unit> = try {
//        firestore.collection("Posts")
//            .document(post.postId)
//            .set(post)
//            .await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun uploadPostImage(imageUri: Uri, postId: String): Result<MediaInfo> =
//        suspendCancellableCoroutine { continuation ->
//            val publicId = UUID.randomUUID().toString()
//            mediaManager.upload(imageUri)
//                .option("public_id", publicId)
//                .option("folder", "post_images/$postId")
//                .callback(object : UploadCallback {
//                    override fun onStart(requestId: String) {}
//                    override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {}
//                    override fun onSuccess(requestId: String, resultData: MutableMap<Any?, Any?>) {
//                        val url = resultData["secure_url"]?.toString()
//                        val returnedPublicId = resultData["public_id"]?.toString()
//                        if (url != null && returnedPublicId != null) {
//                            continuation.resume(Result.success(MediaInfo(url, returnedPublicId)))
//                        } else {
//                            continuation.resume(Result.failure(Exception("Missing URL or Public ID")))
//                        }
//                    }
//
//                    override fun onError(requestId: String, error: ErrorInfo) {
//                        continuation.resume(Result.failure(Exception(error.description)))
//                    }
//
//                    override fun onReschedule(requestId: String, error: ErrorInfo) {}
//                }).dispatch()
//        }
//
//    override suspend fun likePost(postId: String, userId: String): Result<Unit> = try {
//        firestore.collection("Posts").document(postId)
//            .update("likes", FieldValue.arrayUnion(userId))
//            .await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun unlikePost(postId: String, userId: String): Result<Unit> = try {
//        firestore.collection("Posts").document(postId)
//            .update("likes", FieldValue.arrayRemove(userId))
//            .await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun deletePost(postId: String): Result<Unit> = try {
//        firestore.collection("Posts").document(postId).delete().await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun deletePostImage(publicId: String): Result<Unit> = try {
//        withContext(Dispatchers.IO) {
//            mediaManager.cloudinary.uploader().destroy(publicId, emptyMap<String, Any>())
//        }
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Log.w("PostRepositoryImpl", "Delete Cloudinary image failed: ${e.message}")
//        Result.success(Unit)
//    }
//
//    // ===============================
//    // COMMENTS
//    // ===============================
//
//    override fun getComments(postId: String): Flow<List<Comment>> = callbackFlow {
//        val listener = firestore.collection("Comments")
//            .whereEqualTo("postId", postId)
//            .orderBy("timestamp", Query.Direction.ASCENDING)
//            .addSnapshotListener { snapshot, error ->
//                if (error != null) {
//                    close(error)
//                    return@addSnapshotListener
//                }
//                trySend(snapshot?.toObjects(Comment::class.java) ?: emptyList())
//            }
//        awaitClose { listener.remove() }
//    }
//
//    override suspend fun addComment(comment: Comment): Result<Unit> = try {
//        firestore.runTransaction {
//            val newCommentRef = firestore.collection("Comments").document()
//            val commentWithId = comment.copy(commentId = newCommentRef.id)
//            it.set(newCommentRef, commentWithId)
//
//            val postRef = firestore.collection("Posts").document(comment.postId)
//            it.update(postRef, "commentCount", FieldValue.increment(1))
//        }.await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun deleteCommentsByPostId(postId: String): Result<Unit> = try {
//        val comments = firestore.collection("Comments")
//            .whereEqualTo("postId", postId)
//            .get()
//            .await()
//        if (!comments.isEmpty) {
//            val batch: WriteBatch = firestore.batch()
//            comments.documents.forEach { batch.delete(it.reference) }
//            batch.commit().await()
//        }
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    // ===============================
//    // COMMENT REACTIONS & REPLIES
//    // ===============================
//
////    override suspend fun updateCommentReaction(commentId: String, userId: String, isReacting: Boolean): Result<Unit> = try {
////        val updateAction = if (isReacting) FieldValue.arrayUnion(userId) else FieldValue.arrayRemove(userId)
////        firestore.collection("Comments").document(commentId)
////            .update("reactions", updateAction)
////            .await()
////        Result.success(Unit)
////    } catch (e: Exception) {
////        Result.failure(e)
////    }
//
//    override suspend fun addReplyToComment(commentId: String, reply: Reply): Result<Unit> = try {
//        val replyId = UUID.randomUUID().toString()
//        val replyWithId = reply.copy(replyId = replyId)
//        firestore.collection("Comments").document(commentId)
//            .update("replies", FieldValue.arrayUnion(replyWithId))
//            .await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//    override suspend fun updateCommentReaction(comment: Comment) {
//        try {
//            firestore.collection("Comments")
//                .document(comment.commentId)
//                .set(comment)
//                .await()
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
//    }
//
//    override suspend fun reactToComment(commentId: String, userId: String): Result<Unit> = try {
//        firestore.collection("Comments")
//            .document(commentId)
//            .update("reactions", FieldValue.arrayUnion(userId))
//            .await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun unreactToComment(commentId: String, userId: String): Result<Unit> = try {
//        firestore.collection("Comments")
//            .document(commentId)
//            .update("reactions", FieldValue.arrayRemove(userId))
//            .await()
//        Result.success(Unit)
//    } catch (e: Exception) {
//        Result.failure(e)
//    }
//
//    override suspend fun toggleCommentReaction(commentId: String, userId: String, emoji: String) {
//        try {
//            val commentRef = firestore.collection("Comments").document(commentId)
//            firestore.runTransaction { transaction ->
//                val snapshot = transaction.get(commentRef)
//                val reactions = snapshot.get("reactions") as? MutableMap<String, String> ?: mutableMapOf()
//
//                // Nếu đã có emoji này → bỏ đi
//                if (reactions[userId] == emoji) {
//                    reactions.remove(userId)
//                } else {
//                    reactions[userId] = emoji
//                }
//
//                transaction.update(commentRef, "reactions", reactions)
//            }.await()
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
//    }
//
//}

package com.example.vietshare.data.firebase

import android.net.Uri
import android.util.Log
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.example.vietshare.data.model.Comment
import com.example.vietshare.data.model.MediaInfo
import com.example.vietshare.data.model.Post
import com.example.vietshare.data.model.Reply
import com.example.vietshare.domain.repository.PostRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject
import kotlin.coroutines.resume

class PostRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val mediaManager: MediaManager
) : PostRepository {

    companion object {
        private const val TAG = "PostRepositoryImpl"
    }

    // Helper: chuẩn hoá field reactions thành List<String>
    private fun parseReactionsAsList(raw: Any?): List<String> {
        return when (raw) {
            is List<*> -> raw.filterNotNull().map { it.toString() }
            is Map<*, *> -> raw.keys.map { it.toString() } // Map userId->... => dùng keys
            null -> emptyList()
            else -> listOf(raw.toString())
        }
    }

    // ===============================
    // POSTS
    // ===============================

    override fun getPosts(userId: String): Flow<List<Post>> = callbackFlow {
        val listener = firestore.collection("Posts")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val posts = mutableListOf<Post>()
                snapshot?.documents?.forEach { doc ->
                    try {
                        val rawReactions = doc.get("reactions")
                        val reactionsList = parseReactionsAsList(rawReactions)

                        val postObj = try {
                            doc.toObject(Post::class.java)
                        } catch (ex: Exception) {
                            Log.w(TAG, "toObject(Post) failed for ${doc.id}: ${ex.message}")
                            null
                        }

                        val post = postObj?.copy(reactions = reactionsList) ?: run {
                            // build minimal Post if toObject failed
                            Post(
                                postId = doc.id,
                                userId = doc.getString("userId") ?: "",
                                content = doc.getString("content") ?: "",
                                media = (doc.get("media") as? List<*>)?.mapNotNull {
                                    // try to cast or ignore — better to keep empty if unknown type
                                    it as? MediaInfo
                                } ?: emptyList(),
                                mediaUrls = (doc.get("mediaUrls") as? List<*>)?.map { it.toString() } ?: emptyList(),
                                timestamp = doc.getTimestamp("timestamp"),
                                likes = (doc.get("likes") as? List<*>)?.map { it.toString() } ?: emptyList(),
                                commentCount = (doc.getLong("commentCount")?.toInt()) ?: 0,
                                reactions = reactionsList
                            )
                        }
                        posts.add(post)
                    } catch (ex: Exception) {
                        Log.e(TAG, "Failed parse post doc ${doc.id} — skipping. ${ex.message}", ex)
                        // skip this doc to avoid crash
                    }
                }
                trySend(posts)
            }
        awaitClose { listener.remove() }
    }

    override fun getFeedPosts(userIds: List<String>): Flow<List<Post>> = callbackFlow {
        if (userIds.isEmpty()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = firestore.collection("Posts")
            .whereIn("userId", userIds)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val posts = mutableListOf<Post>()
                snapshot?.documents?.forEach { doc ->
                    try {
                        val rawReactions = doc.get("reactions")
                        val reactionsList = parseReactionsAsList(rawReactions)

                        val postObj = try {
                            doc.toObject(Post::class.java)
                        } catch (ex: Exception) {
                            Log.w(TAG, "toObject(Post) failed for ${doc.id}: ${ex.message}")
                            null
                        }

                        val post = postObj?.copy(reactions = reactionsList) ?: run {
                            Post(
                                postId = doc.id,
                                userId = doc.getString("userId") ?: "",
                                content = doc.getString("content") ?: "",
                                media = (doc.get("media") as? List<*>)?.mapNotNull {
                                    it as? MediaInfo
                                } ?: emptyList(),
                                mediaUrls = (doc.get("mediaUrls") as? List<*>)?.map { it.toString() } ?: emptyList(),
                                timestamp = doc.getTimestamp("timestamp"),
                                likes = (doc.get("likes") as? List<*>)?.map { it.toString() } ?: emptyList(),
                                commentCount = (doc.getLong("commentCount")?.toInt()) ?: 0,
                                reactions = reactionsList
                            )
                        }
                        posts.add(post)
                    } catch (ex: Exception) {
                        Log.e(TAG, "Failed parse post doc ${doc.id} — skipping. ${ex.message}", ex)
                    }
                }
                trySend(posts)
            }
        awaitClose { listener.remove() }
    }

    override fun getPost(postId: String): Flow<Post?> = callbackFlow {
        val listener = firestore.collection("Posts").document(postId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val doc = snapshot
                if (doc == null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                try {
                    val rawReactions = doc.get("reactions")
                    val reactionsList = parseReactionsAsList(rawReactions)

                    val postObj = try {
                        doc.toObject(Post::class.java)
                    } catch (ex: Exception) {
                        Log.w(TAG, "toObject(Post) failed for ${doc.id}: ${ex.message}")
                        null
                    }

                    val post = postObj?.copy(reactions = reactionsList) ?: run {
                        Post(
                            postId = doc.id,
                            userId = doc.getString("userId") ?: "",
                            content = doc.getString("content") ?: "",
                            media = (doc.get("media") as? List<*>)?.mapNotNull {
                                it as? MediaInfo
                            } ?: emptyList(),
                            mediaUrls = (doc.get("mediaUrls") as? List<*>)?.map { it.toString() } ?: emptyList(),
                            timestamp = doc.getTimestamp("timestamp"),
                            likes = (doc.get("likes") as? List<*>)?.map { it.toString() } ?: emptyList(),
                            commentCount = (doc.getLong("commentCount")?.toInt()) ?: 0,
                            reactions = reactionsList
                        )
                    }
                    trySend(post)
                } catch (ex: Exception) {
                    Log.e(TAG, "Failed parse post ${doc.id}: ${ex.message}", ex)
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun createPost(post: Post): Result<Unit> = try {
        firestore.collection("Posts")
            .document(post.postId)
            .set(post)
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun uploadPostImage(imageUri: Uri, postId: String): Result<MediaInfo> =
        suspendCancellableCoroutine { continuation ->
            val publicId = UUID.randomUUID().toString()
            mediaManager.upload(imageUri)
                .option("public_id", publicId)
                .option("folder", "post_images/$postId")
                .callback(object : UploadCallback {
                    override fun onStart(requestId: String) {}
                    override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {}
                    override fun onSuccess(requestId: String, resultData: MutableMap<Any?, Any?>) {
                        val url = resultData["secure_url"]?.toString()
                        val returnedPublicId = resultData["public_id"]?.toString()
                        if (url != null && returnedPublicId != null) {
                            continuation.resume(Result.success(MediaInfo(url, returnedPublicId)))
                        } else {
                            continuation.resume(Result.failure(Exception("Missing URL or Public ID")))
                        }
                    }

                    override fun onError(requestId: String, error: ErrorInfo) {
                        continuation.resume(Result.failure(Exception(error.description)))
                    }

                    override fun onReschedule(requestId: String, error: ErrorInfo) {}
                }).dispatch()
        }

    override suspend fun likePost(postId: String, userId: String): Result<Unit> = try {
        firestore.collection("Posts").document(postId)
            .update("likes", FieldValue.arrayUnion(userId))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun unlikePost(postId: String, userId: String): Result<Unit> = try {
        firestore.collection("Posts").document(postId)
            .update("likes", FieldValue.arrayRemove(userId))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deletePost(postId: String): Result<Unit> = try {
        firestore.collection("Posts").document(postId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deletePostImage(publicId: String): Result<Unit> = try {
        withContext(Dispatchers.IO) {
            mediaManager.cloudinary.uploader().destroy(publicId, emptyMap<String, Any>())
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Log.w(TAG, "Delete Cloudinary image failed: ${e.message}")
        Result.success(Unit)
    }

    // ===============================
    // COMMENTS
    // ===============================

    override fun getComments(postId: String): Flow<List<Comment>> = callbackFlow {
        val listener = firestore.collection("Comments")
            .whereEqualTo("postId", postId)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val comments = mutableListOf<Comment>()
                snapshot?.documents?.forEach { doc ->
                    try {
                        val rawReactions = doc.get("reactions")
                        val reactionsList = parseReactionsAsList(rawReactions)

                        val commentObj = try {
                            doc.toObject(Comment::class.java)
                        } catch (ex: Exception) {
                            Log.w(TAG, "toObject(Comment) failed for ${doc.id}: ${ex.message}")
                            null
                        }

                        val comment = commentObj?.copy(reactions = reactionsList) ?: run {
                            Comment(
                                commentId = doc.id,
                                postId = doc.getString("postId") ?: "",
                                senderId = doc.getString("senderId") ?: "",
                                content = doc.getString("content") ?: "",
                                timestamp = doc.getTimestamp("timestamp"),
                                parentCommentId = doc.getString("parentCommentId"),
                                reactions = reactionsList,
                                replies = (doc.get("replies") as? List<*>)?.mapNotNull {
                                    it as? Reply
                                } ?: emptyList(),
                                likes = (doc.get("likes") as? List<*>)?.map { it.toString() } ?: emptyList()
                            )
                        }
                        comments.add(comment)
                    } catch (ex: Exception) {
                        Log.e(TAG, "Failed parse comment doc ${doc.id} — skipping. ${ex.message}", ex)
                    }
                }
                trySend(comments)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addComment(comment: Comment): Result<Unit> = try {
        firestore.runTransaction {
            val newCommentRef = firestore.collection("Comments").document()
            val commentWithId = comment.copy(commentId = newCommentRef.id)
            it.set(newCommentRef, commentWithId)

            val postRef = firestore.collection("Posts").document(comment.postId)
            it.update(postRef, "commentCount", FieldValue.increment(1))
        }.await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteCommentsByPostId(postId: String): Result<Unit> = try {
        val comments = firestore.collection("Comments")
            .whereEqualTo("postId", postId)
            .get()
            .await()
        if (!comments.isEmpty) {
            val batch: WriteBatch = firestore.batch()
            comments.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ===============================
    // COMMENT REACTIONS & REPLIES
    // ===============================

    override suspend fun addReplyToComment(commentId: String, reply: Reply): Result<Unit> = try {
        val replyId = UUID.randomUUID().toString()
        val replyWithId = reply.copy(replyId = replyId)
        firestore.collection("Comments").document(commentId)
            .update("replies", FieldValue.arrayUnion(replyWithId))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateCommentReaction(comment: Comment) {
        try {
            firestore.collection("Comments")
                .document(comment.commentId)
                .set(comment)
                .await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override suspend fun reactToComment(commentId: String, userId: String): Result<Unit> = try {
        firestore.collection("Comments")
            .document(commentId)
            .update("reactions", FieldValue.arrayUnion(userId))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun unreactToComment(commentId: String, userId: String): Result<Unit> = try {
        firestore.collection("Comments")
            .document(commentId)
            .update("reactions", FieldValue.arrayRemove(userId))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Toggle reaction for a comment.
     * - If stored reactions is a Map<userId, emoji> => toggle emoji for user (remove if same emoji)
     * - If stored as List => toggle presence of userId (ignore emoji param)
     * - If no field => create Map with userId->emoji
     */
    override suspend fun toggleCommentReaction(commentId: String, userId: String, emoji: String) {
        try {
            val commentRef = firestore.collection("Comments").document(commentId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(commentRef)
                val raw = snapshot.get("reactions")

                when (raw) {
                    is Map<*, *> -> {
                        // cast safely to MutableMap<String, String>
                        val reactions = raw.toMutableMap().mapKeys { it.key.toString() }.mapValues { it.value?.toString() ?: "" }.toMutableMap()
                        if (reactions[userId] == emoji) {
                            reactions.remove(userId)
                        } else {
                            reactions[userId] = emoji
                        }
                        transaction.update(commentRef, "reactions", reactions)
                    }
                    is List<*> -> {
                        // toggle userId in list (no emoji support)
                        val list = raw.filterNotNull().map { it.toString() }.toMutableList()
                        if (list.contains(userId)) {
                            list.remove(userId)
                        } else {
                            list.add(userId)
                        }
                        transaction.update(commentRef, "reactions", list)
                    }
                    null -> {
                        // no field yet -> create as Map with emoji
                        val m = mapOf(userId to emoji)
                        transaction.update(commentRef, "reactions", m)
                    }
                    else -> {
                        // unknown shape -> overwrite with Map
                        val m = mapOf(userId to emoji)
                        transaction.update(commentRef, "reactions", m)
                    }
                }
            }.await()
        } catch (e: Exception) {
            Log.e(TAG, "toggleCommentReaction failed: ${e.message}", e)
        }
    }

} // end class
