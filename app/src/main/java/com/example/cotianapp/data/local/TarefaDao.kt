package com.example.cotianapp.data.local

import androidx.room.*
import com.example.cotianapp.data.model.TipoLista
import kotlinx.coroutines.flow.Flow

@Dao
interface TarefaDao {

    @Query("SELECT * FROM tabela_tarefas WHERE tipo = :tipo ORDER BY ordem ASC, criadoEm DESC")
    fun obterPorTipo(tipo: TipoLista): Flow<List<TarefaEntity>>

    @Query("SELECT * FROM tabela_tarefas WHERE tipo = :tipo ORDER BY ordem ASC, criadoEm DESC")
    suspend fun obterPorTipoSync(tipo: TipoLista): List<TarefaEntity>

    @Query("SELECT * FROM tabela_tarefas ORDER BY ordem ASC, criadoEm DESC")
    fun obterTodas(): Flow<List<TarefaEntity>>

    @Query("SELECT COALESCE(MAX(ordem), 0) FROM tabela_tarefas WHERE tipo = :tipo")
    suspend fun obterMaiorOrdem(tipo: TipoLista): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(tarefa: TarefaEntity): Long

    @Update
    suspend fun atualizar(tarefa: TarefaEntity): Int

    @Update
    suspend fun atualizarTodas(tarefas: List<TarefaEntity>): Int

    @Delete
    suspend fun deletar(tarefa: TarefaEntity): Int
}
