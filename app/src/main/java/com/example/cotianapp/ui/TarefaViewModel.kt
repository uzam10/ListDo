package com.example.cotianapp.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cotianapp.data.local.AppDatabase
import com.example.cotianapp.data.local.TarefaEntity
import com.example.cotianapp.data.model.Prioridade
import com.example.cotianapp.data.model.TipoLista
import com.example.cotianapp.data.repository.TarefaRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TarefaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TarefaRepository
    private val prefs = application.getSharedPreferences("cotian_prefs", Context.MODE_PRIVATE)
    private val formatoDia = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    val tarefasPontuais: StateFlow<List<TarefaEntity>>
    val habitosDiarios: StateFlow<List<TarefaEntity>>
    val tarefas: StateFlow<List<TarefaEntity>>

    init {
        val dao = AppDatabase.obterBanco(application).tarefaDao()
        repository = TarefaRepository(dao)

        tarefasPontuais = repository.obterPorTipo(TipoLista.TAREFA).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        habitosDiarios = repository.obterPorTipo(TipoLista.HABITO).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        tarefas = tarefasPontuais
        verificarResetMeiaNoite()
    }

    fun obterTarefasPorTipo(tipo: TipoLista): StateFlow<List<TarefaEntity>> {
        return when (tipo) {
            TipoLista.TAREFA -> tarefasPontuais
            TipoLista.HABITO -> habitosDiarios
        }
    }

    /**
     * Verifica se o dia virou (meia-noite) desde o último acesso.
     * Se virou:
     *  - Hábitos concluídos ontem ganham +1 na ofensiva (streak)
     *  - Hábitos não concluídos se a diferença for >= 1 dia perdem a ofensiva
     *  - Todos os hábitos voltam para progresso = 0 e concluida = false
     */
    fun verificarResetMeiaNoite() {
        val hoje = formatoDia.format(Date())
        val ultimoDia = prefs.getString("ultimo_dia_reset", null)

        if (ultimoDia == null) {
            prefs.edit().putString("ultimo_dia_reset", hoje).apply()
            return
        }

        if (ultimoDia != hoje) {
            prefs.edit().putString("ultimo_dia_reset", hoje).apply()
            viewModelScope.launch {
                val habitos = repository.obterPorTipoSync(TipoLista.HABITO)
                if (habitos.isNotEmpty()) {
                    val habitosResetados = habitos.map { habito ->
                        val novaOfensiva = if (habito.concluida) habito.ofensiva + 1 else 0
                        habito.copy(
                            progresso = 0,
                            concluida = false,
                            ofensiva = novaOfensiva
                        )
                    }
                    repository.atualizarTodas(habitosResetados)
                }
            }
        }
    }

    /**
     * Reseta manualmente todos os hábitos do dia atual (mantendo a ofensiva).
     */
    fun resetarTodosHabitosDoDia() {
        viewModelScope.launch {
            val habitos = repository.obterPorTipoSync(TipoLista.HABITO)
            if (habitos.isNotEmpty()) {
                val resetados = habitos.map { it.copy(progresso = 0, concluida = false) }
                repository.atualizarTodas(resetados)
            }
        }
    }

    fun adicionarOuAtualizar(
        id: Long = 0,
        titulo: String,
        prioridade: Prioridade,
        tipo: TipoLista = TipoLista.TAREFA,
        dataLimite: Long? = null,
        meta: Int? = null,
        passo: Int = 1,
        unidade: String? = null
    ) {
        viewModelScope.launch {
            val passoSeguro = passo.coerceAtLeast(1)
            if (id == 0L) {
                val proximaOrdem = repository.obterMaiorOrdem(tipo) + 1
                repository.inserir(
                    TarefaEntity(
                        titulo = titulo,
                        prioridade = prioridade,
                        tipo = tipo,
                        ordem = proximaOrdem,
                        dataLimite = dataLimite,
                        meta = meta,
                        progresso = 0,
                        passo = passoSeguro,
                        unidade = unidade?.takeIf { it.isNotBlank() }
                    )
                )
            } else {
                val listaAtual = if (tipo == TipoLista.TAREFA) tarefasPontuais.value else habitosDiarios.value
                val atual = listaAtual.find { it.id == id } ?: return@launch
                val metaFinal = meta ?: atual.meta ?: 1
                val concluidaAtualizada = if (tipo == TipoLista.HABITO) atual.progresso >= metaFinal else atual.concluida
                repository.atualizar(
                    atual.copy(
                        titulo = titulo,
                        prioridade = prioridade,
                        dataLimite = dataLimite,
                        meta = meta,
                        passo = passoSeguro,
                        unidade = unidade?.takeIf { it.isNotBlank() },
                        concluida = concluidaAtualizada
                    )
                )
            }
        }
    }

    fun alterarProgressoPorDelta(tarefa: TarefaEntity, delta: Int) {
        val meta = (tarefa.meta ?: 1).coerceAtLeast(1)
        val novoProgresso = (tarefa.progresso + delta).coerceIn(0, meta)
        definirProgresso(tarefa, novoProgresso)
    }

    fun definirProgresso(tarefa: TarefaEntity, valor: Int) {
        val meta = (tarefa.meta ?: 1).coerceAtLeast(1)
        val novoProgresso = valor.coerceIn(0, meta)
        viewModelScope.launch {
            repository.atualizar(
                tarefa.copy(
                    progresso = novoProgresso,
                    concluida = novoProgresso >= meta
                )
            )
        }
    }

    fun alternarConclusaoHabitoTotal(tarefa: TarefaEntity) {
        val meta = (tarefa.meta ?: 1).coerceAtLeast(1)
        val vaiConcluir = !tarefa.concluida
        viewModelScope.launch {
            repository.atualizar(
                tarefa.copy(
                    progresso = if (vaiConcluir) meta else 0,
                    concluida = vaiConcluir
                )
            )
        }
    }

    fun reordenar(listaAtualizada: List<TarefaEntity>) {
        viewModelScope.launch {
            val listaComNovaOrdem = listaAtualizada.mapIndexed { index, tarefa ->
                tarefa.copy(ordem = index)
            }
            repository.atualizarTodas(listaComNovaOrdem)
        }
    }

    fun alternarConclusao(tarefa: TarefaEntity) {
        if (tarefa.tipo == TipoLista.HABITO) {
            alternarConclusaoHabitoTotal(tarefa)
            return
        }
        viewModelScope.launch {
            repository.atualizar(tarefa.copy(concluida = !tarefa.concluida))
        }
    }

    fun excluir(tarefa: TarefaEntity) {
        viewModelScope.launch {
            repository.deletar(tarefa)
        }
    }

    fun restaurar(tarefa: TarefaEntity) {
        viewModelScope.launch {
            repository.inserir(tarefa)
        }
    }
}
