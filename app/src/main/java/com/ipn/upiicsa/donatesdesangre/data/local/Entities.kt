package com.ipn.upiicsa.donatesdesangre.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val uid: String,
    val correo: String,
    val nombreCompleto: String,
    val telefono: String,
    val tipoSangre: String,
    val fcmToken: String = "",
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "solicitudes")
data class SolicitudEntity(
    @PrimaryKey val id: String,
    val idSolicitante: String,
    val nombreSolicitante: String,
    val nombrePaciente: String,
    val tipoSangre: String,
    val hospital: String,
    val telefono: String,
    val informacionExtra: String,
    val folio: String,
    val fechaCreacion: Long,
    val estado: String,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val syncStatus: String = "PENDIENTE"
)

@Entity(tableName = "donaciones")
data class DonacionEntity(
    @PrimaryKey val id: String,
    val idSolicitud: String,
    val idDonador: String,
    val nombreDonador: String,
    val telefonoDonador: String,
    val tipoSangreDonador: String,
    val fechaCreacion: Long,
    val estado: String,
    val eliminadaPorSolicitante: Boolean = false,
    val syncStatus: String = "PENDIENTE"
)
