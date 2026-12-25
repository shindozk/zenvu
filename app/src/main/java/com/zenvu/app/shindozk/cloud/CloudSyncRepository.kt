package com.zenvu.app.shindozk.cloud

import android.content.Context
import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.ProjectStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val photoUrl: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val title: String = "",
    val artist: String = "",
    val style: Int = 0,
    val aspectRatio: Int = 0,
    val durationMs: Long = 0L,
    val config: Map<String, Any> = emptyMap(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Usuário precisa estar conectado ao Google para sincronizar.")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "p_${System.currentTimeMillis()}" }
    }

    fun observeCloudProjects(uid: String): Flow<List<CloudProject>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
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

    suspend fun fetchUserProfile(uid: String): Result<UserProfile?> {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            return Result.success(null)
        }
        val docPath = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            val profile = snap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        displayName: String,
        bio: String,
        photoUrl: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Criador Zenvu" }.take(80)
            val safeBio = bio.trim().take(240)
            val safePhoto = photoUrl?.trim()?.take(512)?.takeIf { it.isNotBlank() }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "bio" to safeBio,
                    "photoUrl" to safePhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "bio" to safeBio,
                    "photoUrl" to safePhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncProject(project: ProjectStore.Project, config: Config): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/${project.id}"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(project.id)
            val docRef = db.collection("users").document(uid).collection("projects").document(docId)
            docPath = docRef.path

            val safeName = project.name.trim().ifBlank { "Projeto Zenvu" }.take(120)
            val safeTitle = config.titleText.trim().take(120)
            val safeArtist = config.artistText.trim().take(120)
            val safeStyle = config.style.coerceIn(0, 20)
            val safeRatio = config.aspectRatio.coerceIn(0, 10)
            val safeDuration = project.durationMs.coerceIn(0L, 36_000_000L)
            val cfgMap = configToMap(config)

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "name" to safeName,
                    "title" to safeTitle,
                    "artist" to safeArtist,
                    "style" to safeStyle,
                    "aspectRatio" to safeRatio,
                    "durationMs" to safeDuration,
                    "config" to cfgMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "title" to safeTitle,
                    "artist" to safeArtist,
                    "style" to safeStyle,
                    "aspectRatio" to safeRatio,
                    "durationMs" to safeDuration,
                    "config" to cfgMap,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(projectId)
            val docRef = db.collection("users").document(uid).collection("projects").document(docId)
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

    companion object {
        fun configToMap(c: Config): Map<String, Any> = mapOf(
            "style" to c.style,
            "paletteIndex" to c.paletteIndex,
            "primaryColor" to c.primaryColor,
            "secondaryColor" to c.secondaryColor,
            "bgColor" to c.bgColor,
            "glowEnabled" to c.glowEnabled,
            "glowStrength" to c.glowStrength.toDouble(),
            "sensitivity" to c.sensitivity.toDouble(),
            "barThickness" to c.barThickness.toDouble(),
            "smoothing" to c.smoothing.toDouble(),
            "rotationSpeed" to c.rotationSpeed.toDouble(),
            "scale" to c.scale.toDouble(),
            "verticalOffset" to c.verticalOffset.toDouble(),
            "barCount" to c.barCount,
            "bassShake" to c.bassShake,
            "shakeStrength" to c.shakeStrength.toDouble(),
            "zoomPunch" to c.zoomPunch.toDouble(),
            "chromaticEnabled" to c.chromaticEnabled,
            "chromaticStrength" to c.chromaticStrength.toDouble(),
            "beatFlash" to c.beatFlash,
            "beatSensitivity" to c.beatSensitivity.toDouble(),
            "particlesEnabled" to c.particlesEnabled,
            "particleStyle" to c.particleStyle,
            "particleDensity" to c.particleDensity.toDouble(),
            "particleSpeed" to c.particleSpeed.toDouble(),
            "particleBurst" to c.particleBurst,
            "animatedBg" to c.animatedBg,
            "bgBlur" to c.bgBlur.toDouble(),
            "bgDim" to c.bgDim.toDouble(),
            "vignette" to c.vignette.toDouble(),
            "bgBeatZoom" to c.bgBeatZoom,
            "bgBeatStrength" to c.bgBeatStrength.toDouble(),
            "showCenterCover" to c.showCenterCover,
            "centerSize" to c.centerSize.toDouble(),
            "showText" to c.showText,
            "titleText" to c.titleText.take(120),
            "artistText" to c.artistText.take(120),
            "textPosition" to c.textPosition,
            "textFont" to c.textFont,
            "textAnim" to c.textAnim,
            "textStyle" to c.textStyle,
            "textSize" to c.textSize.toDouble(),
            "aspectRatio" to c.aspectRatio,
            "export1080p" to c.export1080p,
            "exportFps" to c.exportFps,
            "loopAudio" to c.loopAudio,
            "logoEnabled" to c.logoEnabled,
            "logoPosition" to c.logoPosition,
            "logoSize" to c.logoSize.toDouble(),
            "logoOpacity" to c.logoOpacity.toDouble(),
            "shockwave" to c.shockwave,
            "shockwaveStrength" to c.shockwaveStrength.toDouble(),
            "colorOnBeat" to c.colorOnBeat,
            "grainEnabled" to c.grainEnabled,
            "grainAmount" to c.grainAmount.toDouble(),
            "textBeat" to c.textBeat,
            "effectClips" to c.effectClips.take(1024)
        )

        fun mapToConfig(map: Map<String, Any>, base: Config = Config()): Config {
            fun intVal(k: String, d: Int): Int = (map[k] as? Number)?.toInt() ?: d
            fun floatVal(k: String, d: Float): Float = (map[k] as? Number)?.toFloat() ?: d
            fun boolVal(k: String, d: Boolean): Boolean = (map[k] as? Boolean) ?: d
            fun strVal(k: String, d: String): String = (map[k] as? String) ?: d

            return base.copy(
                style = intVal("style", base.style),
                paletteIndex = intVal("paletteIndex", base.paletteIndex),
                primaryColor = intVal("primaryColor", base.primaryColor),
                secondaryColor = intVal("secondaryColor", base.secondaryColor),
                bgColor = intVal("bgColor", base.bgColor),
                glowEnabled = boolVal("glowEnabled", base.glowEnabled),
                glowStrength = floatVal("glowStrength", base.glowStrength),
                sensitivity = floatVal("sensitivity", base.sensitivity),
                barThickness = floatVal("barThickness", base.barThickness),
                smoothing = floatVal("smoothing", base.smoothing),
                rotationSpeed = floatVal("rotationSpeed", base.rotationSpeed),
                scale = floatVal("scale", base.scale),
                verticalOffset = floatVal("verticalOffset", base.verticalOffset),
                barCount = intVal("barCount", base.barCount),
                bassShake = boolVal("bassShake", base.bassShake),
                shakeStrength = floatVal("shakeStrength", base.shakeStrength),
                zoomPunch = floatVal("zoomPunch", base.zoomPunch),
                chromaticEnabled = boolVal("chromaticEnabled", base.chromaticEnabled),
                chromaticStrength = floatVal("chromaticStrength", base.chromaticStrength),
                beatFlash = boolVal("beatFlash", base.beatFlash),
                beatSensitivity = floatVal("beatSensitivity", base.beatSensitivity),
                particlesEnabled = boolVal("particlesEnabled", base.particlesEnabled),
                particleStyle = intVal("particleStyle", base.particleStyle),
                particleDensity = floatVal("particleDensity", base.particleDensity),
                particleSpeed = floatVal("particleSpeed", base.particleSpeed),
                particleBurst = boolVal("particleBurst", base.particleBurst),
                animatedBg = boolVal("animatedBg", base.animatedBg),
                bgBlur = floatVal("bgBlur", base.bgBlur),
                bgDim = floatVal("bgDim", base.bgDim),
                vignette = floatVal("vignette", base.vignette),
                bgBeatZoom = boolVal("bgBeatZoom", base.bgBeatZoom),
                bgBeatStrength = floatVal("bgBeatStrength", base.bgBeatStrength),
                showCenterCover = boolVal("showCenterCover", base.showCenterCover),
                centerSize = floatVal("centerSize", base.centerSize),
                showText = boolVal("showText", base.showText),
                titleText = strVal("titleText", base.titleText),
                artistText = strVal("artistText", base.artistText),
                textPosition = intVal("textPosition", base.textPosition),
                textFont = intVal("textFont", base.textFont),
                textAnim = intVal("textAnim", base.textAnim),
                textStyle = intVal("textStyle", base.textStyle),
                textSize = floatVal("textSize", base.textSize),
                aspectRatio = intVal("aspectRatio", base.aspectRatio),
                export1080p = boolVal("export1080p", base.export1080p),
                exportFps = intVal("exportFps", base.exportFps),
                loopAudio = boolVal("loopAudio", base.loopAudio),
                logoEnabled = boolVal("logoEnabled", base.logoEnabled),
                logoPosition = intVal("logoPosition", base.logoPosition),
                logoSize = floatVal("logoSize", base.logoSize),
                logoOpacity = floatVal("logoOpacity", base.logoOpacity),
                shockwave = boolVal("shockwave", base.shockwave),
                shockwaveStrength = floatVal("shockwaveStrength", base.shockwaveStrength),
                colorOnBeat = boolVal("colorOnBeat", base.colorOnBeat),
                grainEnabled = boolVal("grainEnabled", base.grainEnabled),
                grainAmount = floatVal("grainAmount", base.grainAmount),
                textBeat = boolVal("textBeat", base.textBeat),
                effectClips = strVal("effectClips", base.effectClips)
            )
        }
    }
}
