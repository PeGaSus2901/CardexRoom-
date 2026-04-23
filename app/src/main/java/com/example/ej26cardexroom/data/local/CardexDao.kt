package com.example.ej26cardexroom.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CardexDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(cardex: CardexEntity)

    @Update
    suspend fun update(cardex: CardexEntity)

    @Delete
    suspend fun delete(cardex: CardexEntity)

    @Query("SELECT * FROM cardex WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): CardexEntity?

    @Query("""
        SELECT m.clave AS materiaClave, m.nombre, m.creditos, m.semestrePlan, 
               c.id, c.semestreCursado, c.anio, c.periodo, c.calificacion
        FROM cardex c
        INNER JOIN materias m ON m.clave = c.materiaClave
        ORDER BY c.semestreCursado, c.anio, c.periodo
    """)
    fun getSoloCalificadas(): Flow<List<CardexDetalle>>

    @Query("""
        SELECT m.clave AS materiaClave, m.nombre, m.creditos, m.semestrePlan, 
               c.id, c.semestreCursado, c.anio, c.periodo, c.calificacion
        FROM cardex c
        INNER JOIN materias m ON m.clave = c.materiaClave
        WHERE m.semestrePlan = :semestre
        ORDER BY m.clave
    """)
    fun getCalificadasBySemestre(semestre: Int): Flow<List<CardexDetalle>>

    @Query("""
        SELECT m.clave AS materiaClave, m.nombre, m.creditos, m.semestrePlan, 
               c.id, c.semestreCursado, c.anio, c.periodo, c.calificacion
        FROM materias m
        LEFT JOIN cardex c ON m.clave = c.materiaClave
        WHERE c.id IS NULL
        ORDER BY m.semestrePlan, m.clave
    """)
    fun getMateriasPendientes(): Flow<List<CardexDetalle>>

    @Query("""
        SELECT m.clave AS materiaClave, m.nombre, m.creditos, m.semestrePlan, 
               c.id, c.semestreCursado, c.anio, c.periodo, c.calificacion
        FROM materias m
        LEFT JOIN cardex c ON m.clave = c.materiaClave
        WHERE c.id IS NULL AND m.semestrePlan = :semestre
        ORDER BY m.clave
    """)
    fun getPendientesBySemestre(semestre: Int): Flow<List<CardexDetalle>>

    @Query("SELECT COALESCE(SUM(m.creditos), 0) FROM cardex c INNER JOIN materias m ON m.clave = c.materiaClave WHERE c.calificacion >= 70")
    fun getCreditosAprobados(): Flow<Int>

    @Query("SELECT COALESCE(AVG(calificacion), 0.0) FROM cardex")
    fun getPromedio(): Flow<Double>
}
