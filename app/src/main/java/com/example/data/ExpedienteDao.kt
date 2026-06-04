package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpedienteDao {
    @Query("SELECT * FROM expedientes ORDER BY fechaCreacion DESC")
    fun getAllExpedientes(): Flow<List<Expediente>>

    @Query("SELECT * FROM expedientes WHERE id = :id")
    suspend fun getExpedienteById(id: Long): Expediente?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpediente(expediente: Expediente): Long

    @Update
    suspend fun updateExpediente(expediente: Expediente)

    @Delete
    suspend fun deleteExpediente(expediente: Expediente)

    @Query("DELETE FROM expedientes WHERE id = :id")
    suspend fun deleteExpedienteById(id: Long)
}
