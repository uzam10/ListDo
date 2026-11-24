package com.example.cotianapp.data.repository

import com.example.cotianapp.data.local.TarefaDao
import com.example.cotianapp.data.local.TarefaEntity
import com.example.cotianapp.data.model.TipoLista
import kotlinx.coroutines.flow.Flow

class TarefaRepository(private val dao: TarefaDao) {

    val todasTarefas: Flow<List<TarefaEntity>> = dao.obterTodas()

    fun obterPorTipo(tipo: TipoLista): Flow<List<TarefaEntity>> = dao.obterPorTipo(tipo)

    suspend fun obterPorTipoSync(tipo: TipoLista): List<TarefaEntity> = dao.obterPorTipoSync(tipo)

    suspend fun obterMaiorOrdem(tipo: TipoLista): Int = dao.obterMaiorOrdem(tipo)

    suspend fun inserir(tarefa: TarefaEntity): Long = dao.inserir(tarefa)

    suspend fun atualizar(tarefa: TarefaEntity): Int = dao.atualizar(tarefa)

    suspend fun atualizarTodas(tarefas: List<TarefaEntity>): Int = dao.atualizarTodas(tarefas)

    suspend fun deletar(tarefa: TarefaEntity): Int = dao.deletar(tarefa)
}
