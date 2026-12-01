package com.ipn.upiicsa.donatesdesangre.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios WHERE uid = :uid LIMIT 1")
    fun getUsuarioFlow(uid: String): Flow<UsuarioEntity?>

    @Query("SELECT * FROM usuarios WHERE uid = :uid LIMIT 1")
    suspend fun getUsuario(uid: String): UsuarioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(usuario: UsuarioEntity)

    @Query("SELECT * FROM usuarios WHERE syncStatus = 'PENDIENTE'")
    suspend fun getPendingUsuarios(): List<UsuarioEntity>
}

@Dao
interface SolicitudDao {
    @Query("SELECT * FROM solicitudes WHERE estado = 'ACTIVA' AND idSolicitante != :currentUid ORDER BY fechaCreacion DESC")
    fun getActiveRequestsForDonor(currentUid: String): Flow<List<SolicitudEntity>>

    @Query("SELECT * FROM solicitudes WHERE idSolicitante = :uid ORDER BY fechaCreacion DESC")
    fun getMyRequests(uid: String): Flow<List<SolicitudEntity>>

    @Query("SELECT * FROM solicitudes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SolicitudEntity?

    @Query("SELECT * FROM solicitudes WHERE id = :id LIMIT 1")
    fun getByIdFlow(id: String): Flow<SolicitudEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(solicitud: SolicitudEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(solicitudes: List<SolicitudEntity>)

    @Query("SELECT * FROM solicitudes WHERE syncStatus = 'PENDIENTE'")
    suspend fun getPendingSolicitudes(): List<SolicitudEntity>

    @Query("SELECT id FROM solicitudes WHERE estado = 'COMPLETADA' AND fechaCreacion < :cutoffTimestamp")
    suspend fun getOldCompletedRequestIds(cutoffTimestamp: Long): List<String>

    @Query("DELETE FROM solicitudes WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface DonacionDao {
    @Query("SELECT * FROM donaciones WHERE idSolicitud = :requestId AND eliminadaPorSolicitante = 0 ORDER BY fechaCreacion ASC")
    fun getDonorsForRequest(requestId: String): Flow<List<DonacionEntity>>

    @Query("SELECT * FROM donaciones WHERE idSolicitud = :requestId")
    suspend fun getAllDonationsForRequestSync(requestId: String): List<DonacionEntity>

    @Query("SELECT * FROM donaciones WHERE idDonador = :donorUid ORDER BY fechaCreacion DESC")
    fun getMyDonations(donorUid: String): Flow<List<DonacionEntity>>

    @Query("SELECT idSolicitud FROM donaciones WHERE idDonador = :donorUid")
    fun getDonatedRequestIdsFlow(donorUid: String): Flow<List<String>>

    @Query("SELECT * FROM donaciones WHERE id = :id LIMIT 1")
    fun getByIdFlow(id: String): Flow<DonacionEntity?>

    @Query("SELECT * FROM donaciones WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DonacionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(donacion: DonacionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(donaciones: List<DonacionEntity>)

    @Query("SELECT * FROM donaciones WHERE syncStatus = 'PENDIENTE'")
    suspend fun getPendingDonaciones(): List<DonacionEntity>

    @Query("SELECT id FROM donaciones WHERE (estado = 'RECHAZADA' AND fechaCreacion < :cutoffTimestamp) OR idSolicitud IN (:completedRequestIds)")
    suspend fun getDonationsToCleanup(cutoffTimestamp: Long, completedRequestIds: List<String>): List<String>

    @Query("DELETE FROM donaciones WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
