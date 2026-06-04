package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expedientes")
data class Expediente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaCreacion: Long = System.currentTimeMillis(),
    val folio: String,
    val nombreOriginal: String,
    val tamanioOriginal: Long,
    val hashOriginal: String,
    val nombreP7m: String,
    val hashP7m: String,
    val firmanteInfo: String,
    val hashManiBase: String,
    val merkleRoot: String,
    val jsonManifestBase: String,
    val jsonManifestFinal: String,
    val nom151Estado: String, // "MOCK_OK", "PSC_REAL_OK", "NO_SOLICITADO"
    val nom151Respuesta: String?, // String content (ASN.1 decoded summary or base64)
    val bitcoinTxid: String?,
    val bitcoinStatus: String, // "NO_ANCLADO", "CONFIRMADO", "MOCK_CONFIRMADO"
    val bitcoinRed: String, // "testnet", "mainnet"
    val logsAuditoria: String // JSON audit trail
)
