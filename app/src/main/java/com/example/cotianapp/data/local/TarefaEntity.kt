package com.example.cotianapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.cotianapp.data.model.Prioridade
import com.example.cotianapp.data.model.TipoLista

@Entity(tableName = "tabela_tarefas")
data class TarefaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val titulo: String,
    val concluida: Boolean = false,
    val prioridade: Prioridade = Prioridade.MEDIA,
    val tipo: TipoLista = TipoLista.TAREFA,
    val ordem: Int = 0,
    val dataLimite: Long? = null,
    val meta: Int? = null,
    val progresso: Int = 0,
    val passo: Int = 1,
    val unidade: String? = null,
    val ofensiva: Int = 0,
    val criadoEm: Long = System.currentTimeMillis()
)
