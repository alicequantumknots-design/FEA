package com.example.data

import kotlinx.coroutines.flow.Flow

class ExpedienteRepository(private val expedienteDao: ExpedienteDao) {
    val allExpedientes: Flow<List<Expediente>> = expedienteDao.getAllExpedientes()

    suspend fun getById(id: Long): Expediente? = expedienteDao.getExpedienteById(id)

    suspend fun insert(expediente: Expediente): Long = expedienteDao.insertExpediente(expediente)

    suspend fun update(expediente: Expediente) = expedienteDao.updateExpediente(expediente)

    suspend fun delete(expediente: Expediente) = expedienteDao.deleteExpediente(expediente)

    suspend fun deleteById(id: Long) = expedienteDao.deleteExpedienteById(id)
}
