package com.example.cotianapp

import com.example.cotianapp.data.local.Converters
import com.example.cotianapp.data.local.TarefaEntity
import com.example.cotianapp.data.model.Prioridade
import com.example.cotianapp.data.model.TipoLista
import org.junit.Assert.*
import org.junit.Test
import java.util.Collections

class TarefaLogicaTest {

    private val converters = Converters()

    @Test
    fun `teste 1 - incremento de habito com passo personalizado (ex 250ml em meta de 2000ml)`() {
        var habito = TarefaEntity(
            id = 1,
            titulo = "Beber 2L de água",
            tipo = TipoLista.HABITO,
            meta = 2000,
            progresso = 0,
            passo = 250,
            unidade = "ml"
        )

        // Simula 3 cliques no botão (+)
        repeat(3) {
            val meta = (habito.meta ?: 1).coerceAtLeast(1)
            val novoProgresso = (habito.progresso + habito.passo).coerceIn(0, meta)
            habito = habito.copy(progresso = novoProgresso, concluida = novoProgresso >= meta)
        }

        assertEquals(750, habito.progresso)
        assertFalse(habito.concluida)

        // Simula atalho de concluir 100%
        val meta = habito.meta!!
        habito = habito.copy(progresso = meta, concluida = true)
        assertEquals(2000, habito.progresso)
        assertTrue(habito.concluida)
    }

    @Test
    fun `teste 2 - decremento nunca fica abaixo de zero e desmarca conclusao se diminuir da meta`() {
        var habito = TarefaEntity(
            id = 2,
            titulo = "Ler 20 páginas",
            tipo = TipoLista.HABITO,
            meta = 20,
            progresso = 20,
            passo = 5,
            concluida = true
        )

        // Diminui 1 passo (-5)
        val meta = habito.meta!!
        val novoProgresso = (habito.progresso - habito.passo).coerceIn(0, meta)
        habito = habito.copy(progresso = novoProgresso, concluida = novoProgresso >= meta)

        assertEquals(15, habito.progresso)
        assertFalse(habito.concluida)

        // Tenta diminuir além de zero (-50)
        val progressoZero = (habito.progresso - 50).coerceIn(0, meta)
        habito = habito.copy(progresso = progressoZero, concluida = progressoZero >= meta)
        assertEquals(0, habito.progresso)
    }

    @Test
    fun `teste 3 - reset da meia noite zera progresso e incrementa ofensiva apenas dos concluidos`() {
        val habitosOntem = listOf(
            TarefaEntity(
                id = 1,
                titulo = "Meditar",
                tipo = TipoLista.HABITO,
                meta = 1,
                progresso = 1,
                concluida = true,
                ofensiva = 4
            ),
            TarefaEntity(
                id = 2,
                titulo = "Estudar Inglês",
                tipo = TipoLista.HABITO,
                meta = 30,
                progresso = 10,
                concluida = false,
                ofensiva = 3
            )
        )

        // Simula virada da meia-noite
        val habitosHoje = habitosOntem.map { habito ->
            val novaOfensiva = if (habito.concluida) habito.ofensiva + 1 else 0
            habito.copy(progresso = 0, concluida = false, ofensiva = novaOfensiva)
        }

        // Hábito 1 estava concluído: ofensiva vai de 4 para 5 e progresso zera
        assertEquals(0, habitosHoje[0].progresso)
        assertFalse(habitosHoje[0].concluida)
        assertEquals(5, habitosHoje[0].ofensiva)

        // Hábito 2 não foi concluído: ofensiva zera e progresso zera
        assertEquals(0, habitosHoje[1].progresso)
        assertFalse(habitosHoje[1].concluida)
        assertEquals(0, habitosHoje[1].ofensiva)
    }

    @Test
    fun `teste 4 - reordenacao drag and drop mantem IDs estaveis e atualiza campo ordem`() {
        val lista = mutableListOf(
            TarefaEntity(id = 10L, titulo = "Item A", ordem = 0),
            TarefaEntity(id = 20L, titulo = "Item B", ordem = 1),
            TarefaEntity(id = 30L, titulo = "Item C", ordem = 2)
        )

        // Simula arrastar o primeiro item (0) para a última posição (2)
        val from = 0
        val to = 2
        for (i in from until to) {
            Collections.swap(lista, i, i + 1)
        }

        val listaPersistida = lista.mapIndexed { index, tarefa -> tarefa.copy(ordem = index) }

        assertEquals(20L, listaPersistida[0].id)
        assertEquals(0, listaPersistida[0].ordem)

        assertEquals(30L, listaPersistida[1].id)
        assertEquals(1, listaPersistida[1].ordem)

        assertEquals(10L, listaPersistida[2].id)
        assertEquals(2, listaPersistida[2].ordem)
    }

    @Test
    fun `teste 5 - conversores do Room para Prioridade e TipoLista`() {
        Prioridade.entries.forEach { p ->
            val str = converters.fromPrioridade(p)
            assertEquals(p, converters.toPrioridade(str))
        }
        TipoLista.entries.forEach { t ->
            val str = converters.fromTipoLista(t)
            assertEquals(t, converters.toTipoLista(str))
        }
    }
}
