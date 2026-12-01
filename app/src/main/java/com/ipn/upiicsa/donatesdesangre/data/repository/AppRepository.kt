package com.ipn.upiicsa.donatesdesangre.data.repository

import android.content.Context
import androidx.work.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.ipn.upiicsa.donatesdesangre.data.local.*
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import com.ipn.upiicsa.donatesdesangre.util.NetworkMonitor
import com.ipn.upiicsa.donatesdesangre.worker.SyncWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AppRepository(
    private val context: Context,
    private val db: AppDatabase,
    val prefs: UserPreferences
) {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val networkMonitor = NetworkMonitor(context)

    fun getCurrentUid(): String? = auth.currentUser?.uid
    fun getCurrentEmail(): String? = auth.currentUser?.email

    suspend fun registerUser(email: String, password: String): Result<String> = runCatching {
        val res = auth.createUserWithEmailAndPassword(email, password).await()
        res.user?.uid ?: throw Exception("Error al obtener UID")
    }

    suspend fun loginUser(email: String, password: String): Result<String> = runCatching {
        val res = auth.signInWithEmailAndPassword(email, password).await()
        val uid = res.user?.uid ?: throw Exception("Usuario no encontrado")
        syncUserFromCloud(uid)
        refreshRemoteData()
        uid
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email).await()
    }

    suspend fun updatePassword(newPassword: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw Exception("Sesión no iniciada")
        user.updatePassword(newPassword).await()
    }

    fun logout() {
        auth.signOut()
    }

    fun getUserFlow(uid: String): Flow<UsuarioEntity?> = db.usuarioDao().getUsuarioFlow(uid)
    suspend fun getUserLocal(uid: String): UsuarioEntity? = db.usuarioDao().getUsuario(uid)

    suspend fun syncUserFromCloud(uid: String) {
        if (!networkMonitor.isOnline()) return
        try {
            val doc = firestore.collection("usuarios").document(uid).get().await()
            if (doc.exists()) {
                val entity = UsuarioEntity(
                    uid = uid,
                    correo = doc.getString("correo") ?: getCurrentEmail() ?: "",
                    nombreCompleto = doc.getString("nombreCompleto") ?: "",
                    telefono = doc.getString("telefono") ?: "",
                    tipoSangre = doc.getString("tipoSangre") ?: "",
                    fcmToken = doc.getString("fcmToken") ?: "",
                    syncStatus = "SINCRONIZADO"
                )
                db.usuarioDao().insertOrUpdate(entity)
            }
        } catch (_: Exception) { }
    }

    suspend fun saveUserProfile(nombre: String, telefono: String, tipoSangre: String): Result<Unit> = runCatching {
        val uid = getCurrentUid() ?: throw Exception("Sesión inválida")
        val correo = getCurrentEmail() ?: ""
        val token = try { FirebaseMessaging.getInstance().token.await() } catch (_: Exception) { "" }

        val usuario = UsuarioEntity(
            uid = uid,
            correo = correo,
            nombreCompleto = nombre.trim(),
            telefono = telefono.trim(),
            tipoSangre = tipoSangre,
            fcmToken = token,
            syncStatus = "PENDIENTE"
        )
        db.usuarioDao().insertOrUpdate(usuario)

        if (networkMonitor.isOnline()) {
            firestore.collection("usuarios").document(uid).set(usuario.copy(syncStatus = "SINCRONIZADO")).await()
            db.usuarioDao().insertOrUpdate(usuario.copy(syncStatus = "SINCRONIZADO"))
        } else {
            enqueueSyncWorker()
        }
    }

    fun getActiveRequestsForDonor(uid: String): Flow<List<SolicitudEntity>> =
        db.solicitudDao().getActiveRequestsForDonor(uid)

    fun getMyRequests(uid: String): Flow<List<SolicitudEntity>> =
        db.solicitudDao().getMyRequests(uid)

    fun getRequestByIdFlow(id: String): Flow<SolicitudEntity?> =
        db.solicitudDao().getByIdFlow(id)

    suspend fun getRequestById(id: String): SolicitudEntity? =
        db.solicitudDao().getById(id)

    suspend fun createSolicitud(
        nombrePaciente: String,
        tipoSangre: String,
        hospital: String,
        infoExtra: String,
        latitud: Double?,
        longitud: Double?
    ): Result<SolicitudEntity> = runCatching {
        val uid = getCurrentUid() ?: throw Exception("No autenticado")
        val user = db.usuarioDao().getUsuario(uid) ?: throw Exception("Perfil incompleto")
        val now = System.currentTimeMillis()

        val solicitud = SolicitudEntity(
            id = UUID.randomUUID().toString(),
            idSolicitante = uid,
            nombreSolicitante = user.nombreCompleto,
            nombrePaciente = nombrePaciente.trim(),
            tipoSangre = tipoSangre,
            hospital = hospital.trim(),
            telefono = user.telefono,
            informacionExtra = infoExtra.trim(),
            folio = DateUtils.generateFolio(now),
            fechaCreacion = now,
            estado = "ACTIVA",
            latitud = latitud,
            longitud = longitud,
            syncStatus = "PENDIENTE"
        )

        db.solicitudDao().insertOrUpdate(solicitud)

        if (networkMonitor.isOnline()) {
            try {
                firestore.collection("solicitudes").document(solicitud.id)
                    .set(solicitud.copy(syncStatus = "SINCRONIZADO")).await()
                db.solicitudDao().insertOrUpdate(solicitud.copy(syncStatus = "SINCRONIZADO"))
            } catch (_: Exception) {
                enqueueSyncWorker()
            }
        } else {
            enqueueSyncWorker()
        }
        solicitud
    }

    fun getDonorsForRequest(requestId: String): Flow<List<DonacionEntity>> =
        db.donacionDao().getDonorsForRequest(requestId)

    fun getMyDonations(donorUid: String): Flow<List<DonacionEntity>> =
        db.donacionDao().getMyDonations(donorUid)

    fun getDonatedRequestIdsFlow(donorUid: String): Flow<List<String>> =
        db.donacionDao().getDonatedRequestIdsFlow(donorUid)

    fun getDonationByIdFlow(id: String): Flow<DonacionEntity?> =
        db.donacionDao().getByIdFlow(id)

    suspend fun createDonation(solicitud: SolicitudEntity): Result<Unit> = runCatching {
        val uid = getCurrentUid() ?: throw Exception("No autenticado")
        if (solicitud.idSolicitante == uid) throw Exception("No puedes donar a tu propia solicitud")

        val donor = db.usuarioDao().getUsuario(uid) ?: throw Exception("Perfil no encontrado")
        val donacion = DonacionEntity(
            id = UUID.randomUUID().toString(),
            idSolicitud = solicitud.id,
            idDonador = uid,
            nombreDonador = donor.nombreCompleto,
            telefonoDonador = donor.telefono,
            tipoSangreDonador = donor.tipoSangre,
            fechaCreacion = System.currentTimeMillis(),
            estado = "EN_ESPERA",
            eliminadaPorSolicitante = false,
            syncStatus = "PENDIENTE"
        )

        db.donacionDao().insertOrUpdate(donacion)

        if (networkMonitor.isOnline()) {
            try {
                firestore.collection("donaciones").document(donacion.id)
                    .set(donacion.copy(syncStatus = "SINCRONIZADO")).await()
                db.donacionDao().insertOrUpdate(donacion.copy(syncStatus = "SINCRONIZADO"))
                queuePushNotification(
                    recipientUid = solicitud.idSolicitante,
                    title = "Nueva oferta de donación",
                    body = "Alguien quiere donarte sangre",
                    targetScreen = "DONOR_DETAIL",
                    targetId = donacion.id
                )
            } catch (_: Exception) {
                enqueueSyncWorker()
            }
        } else {
            enqueueSyncWorker()
        }
    }

    suspend fun acceptDonation(donacion: DonacionEntity): Result<Unit> = runCatching {
        val accepted = donacion.copy(estado = "ACEPTADA", syncStatus = "PENDIENTE")
        db.donacionDao().insertOrUpdate(accepted)

        val solicitud = db.solicitudDao().getById(donacion.idSolicitud)
        if (solicitud != null) {
            db.solicitudDao().insertOrUpdate(solicitud.copy(estado = "COMPLETADA", syncStatus = "PENDIENTE"))
        }

        val allDonations = db.donacionDao().getAllDonationsForRequestSync(donacion.idSolicitud)
        val otherPending = allDonations.filter { it.id != donacion.id && it.estado == "EN_ESPERA" }

        otherPending.forEach { other ->
            db.donacionDao().insertOrUpdate(other.copy(estado = "RECHAZADA", syncStatus = "PENDIENTE"))
        }

        if (networkMonitor.isOnline()) {
            syncPendingChanges()
            queuePushNotification(
                recipientUid = donacion.idDonador,
                title = "¡Donación aceptada!",
                body = "Tu donación fue aceptada. Revisa los datos de contacto.",
                targetScreen = "DONATION_DETAIL",
                targetId = donacion.id
            )
            otherPending.forEach { other ->
                queuePushNotification(
                    recipientUid = other.idDonador,
                    title = "Actualización de solicitud",
                    body = "Tu donación fue rechazada porque la solicitud ya fue cubierta.",
                    targetScreen = "DONATION_DETAIL",
                    targetId = other.id
                )
            }
        } else {
            enqueueSyncWorker()
        }
    }

    suspend fun rejectDonation(donacion: DonacionEntity): Result<Unit> = runCatching {
        val rejected = donacion.copy(
            estado = "RECHAZADA",
            eliminadaPorSolicitante = true,
            syncStatus = "PENDIENTE"
        )
        db.donacionDao().insertOrUpdate(rejected)

        if (networkMonitor.isOnline()) {
            syncPendingChanges()
            queuePushNotification(
                recipientUid = donacion.idDonador,
                title = "Actualización de donación",
                body = "Tu donación fue rechazada.",
                targetScreen = "DONATION_DETAIL",
                targetId = donacion.id
            )
        } else {
            enqueueSyncWorker()
        }
    }

    private suspend fun queuePushNotification(
        recipientUid: String,
        title: String,
        body: String,
        targetScreen: String,
        targetId: String
    ) {
        try {
            val payload = hashMapOf(
                "recipientUid" to recipientUid,
                "title" to title,
                "body" to body,
                "targetScreen" to targetScreen,
                "targetId" to targetId,
                "createdAt" to System.currentTimeMillis()
            )
            firestore.collection("notificaciones_push").add(payload).await()
        } catch (_: Exception) { }
    }

    suspend fun syncPendingChanges() {
        if (!networkMonitor.isOnline()) return

        db.usuarioDao().getPendingUsuarios().forEach { user ->
            firestore.collection("usuarios").document(user.uid)
                .set(user.copy(syncStatus = "SINCRONIZADO")).await()
            db.usuarioDao().insertOrUpdate(user.copy(syncStatus = "SINCRONIZADO"))
        }

        db.solicitudDao().getPendingSolicitudes().forEach { sol ->
            firestore.collection("solicitudes").document(sol.id)
                .set(sol.copy(syncStatus = "SINCRONIZADO")).await()
            db.solicitudDao().insertOrUpdate(sol.copy(syncStatus = "SINCRONIZADO"))
        }

        db.donacionDao().getPendingDonaciones().forEach { don ->
            firestore.collection("donaciones").document(don.id)
                .set(don.copy(syncStatus = "SINCRONIZADO")).await()
            db.donacionDao().insertOrUpdate(don.copy(syncStatus = "SINCRONIZADO"))
        }
    }

    suspend fun refreshRemoteData() {
        if (!networkMonitor.isOnline()) return
        try {
            val solSnapshot = firestore.collection("solicitudes").get().await()
            val solicitudes = solSnapshot.documents.mapNotNull { doc ->
                SolicitudEntity(
                    id = doc.getString("id") ?: return@mapNotNull null,
                    idSolicitante = doc.getString("idSolicitante") ?: "",
                    nombreSolicitante = doc.getString("nombreSolicitante") ?: "",
                    nombrePaciente = doc.getString("nombrePaciente") ?: "",
                    tipoSangre = doc.getString("tipoSangre") ?: "",
                    hospital = doc.getString("hospital") ?: "",
                    telefono = doc.getString("telefono") ?: "",
                    informacionExtra = doc.getString("informacionExtra") ?: "",
                    folio = doc.getString("folio") ?: "",
                    fechaCreacion = doc.getLong("fechaCreacion") ?: 0L,
                    estado = doc.getString("estado") ?: "ACTIVA",
                    latitud = doc.getDouble("latitud"),
                    longitud = doc.getDouble("longitud"),
                    syncStatus = "SINCRONIZADO"
                )
            }
            db.solicitudDao().insertAll(solicitudes)

            val donSnapshot = firestore.collection("donaciones").get().await()
            val donaciones = donSnapshot.documents.mapNotNull { doc ->
                DonacionEntity(
                    id = doc.getString("id") ?: return@mapNotNull null,
                    idSolicitud = doc.getString("idSolicitud") ?: "",
                    idDonador = doc.getString("idDonador") ?: "",
                    nombreDonador = doc.getString("nombreDonador") ?: "",
                    telefonoDonador = doc.getString("telefonoDonador") ?: "",
                    tipoSangreDonador = doc.getString("tipoSangreDonador") ?: "",
                    fechaCreacion = doc.getLong("fechaCreacion") ?: 0L,
                    estado = doc.getString("estado") ?: "EN_ESPERA",
                    eliminadaPorSolicitante = doc.getBoolean("eliminadaPorSolicitante") ?: false,
                    syncStatus = "SINCRONIZADO"
                )
            }
            db.donacionDao().insertAll(donaciones)
        } catch (_: Exception) { }
    }

    fun enqueueSyncWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "offline_sync_work",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
