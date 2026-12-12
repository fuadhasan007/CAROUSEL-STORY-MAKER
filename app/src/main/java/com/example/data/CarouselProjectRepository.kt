package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AspectRatioOption
import com.example.model.BackgroundTexture
import com.example.model.CanvasLayer
import com.example.model.CarouselProject
import com.example.model.TemplateCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CarouselProjectRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to access cloud projects.")
    }

    private fun projectsCollection(uid: String) =
        db.collection("users").document(uid).collection("projects")

    fun observeProjects(): Flow<List<CarouselProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            projectsCollection(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseProjectDocument(doc) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProject(project: CarouselProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val sanitizedTitle = project.title.trim().ifBlank { "Untitled Carousel" }.take(100)
            val sanitizedSlides = project.slideCount.coerceIn(2, 10)
            val sanitizedLayers = project.layers.take(40).map { it.toFirestoreMap() }
            val sanitizedCaption = project.caption?.trim()?.take(2200)
            val docId = "proj_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = projectsCollection(uid).document(docId)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to sanitizedTitle,
                "aspectRatio" to AspectRatioOption.fromRaw(project.aspectRatio).name,
                "slideCount" to sanitizedSlides,
                "backgroundColorHex" to normalizeHex(project.backgroundColorHex),
                "backgroundTexture" to BackgroundTexture.fromRaw(project.backgroundTexture).name,
                "templateCategory" to TemplateCategory.fromRaw(project.templateCategory).name,
                "layers" to sanitizedLayers,
                "caption" to sanitizedCaption,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.mapValues { it.value!! }

            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProject(project: CarouselProject): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank()) { "Project ID must not be blank for update" }
            val sanitizedTitle = project.title.trim().ifBlank { "Untitled Carousel" }.take(100)
            val sanitizedSlides = project.slideCount.coerceIn(2, 10)
            val sanitizedLayers = project.layers.take(40).map { it.toFirestoreMap() }
            val sanitizedCaption = project.caption?.trim()?.take(2200)

            val docRef = projectsCollection(uid).document(project.id)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any?>(
                "title" to sanitizedTitle,
                "aspectRatio" to AspectRatioOption.fromRaw(project.aspectRatio).name,
                "slideCount" to sanitizedSlides,
                "backgroundColorHex" to normalizeHex(project.backgroundColorHex),
                "backgroundTexture" to BackgroundTexture.fromRaw(project.backgroundTexture).name,
                "templateCategory" to TemplateCategory.fromRaw(project.templateCategory).name,
                "layers" to sanitizedLayers,
                "caption" to sanitizedCaption,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.mapValues { it.value!! }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank for delete" }
            val docRef = projectsCollection(uid).document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun duplicateProject(source: CarouselProject): Result<String> {
        val copyTitle = "${source.title.trim().take(92)} Copy"
        return createProject(
            source.copy(
                id = "",
                title = copyTitle,
                createdAt = null,
                updatedAt = null
            )
        )
    }

    private fun parseProjectDocument(doc: DocumentSnapshot): CarouselProject? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val rawLayers = data["layers"] as? List<*> ?: emptyList<Any>()
        val layers = rawLayers.mapNotNull { entry ->
            @Suppress("UNCHECKED_CAST")
            (entry as? Map<String, Any?>)?.let { CanvasLayer.fromFirestoreMap(it) }
        }
        return CarouselProject(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            title = data["title"] as? String ?: "Untitled Carousel",
            aspectRatio = AspectRatioOption.fromRaw(data["aspectRatio"] as? String).name,
            slideCount = (data["slideCount"] as? Number)?.toInt()?.coerceIn(2, 10) ?: 4,
            backgroundColorHex = normalizeHex(data["backgroundColorHex"] as? String),
            backgroundTexture = BackgroundTexture.fromRaw(data["backgroundTexture"] as? String).name,
            templateCategory = TemplateCategory.fromRaw(data["templateCategory"] as? String).name,
            layers = layers,
            caption = data["caption"] as? String,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun normalizeHex(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        return if (cleaned.startsWith("#") && cleaned.length in 7..9) cleaned else "#FAF9F6"
    }
}
