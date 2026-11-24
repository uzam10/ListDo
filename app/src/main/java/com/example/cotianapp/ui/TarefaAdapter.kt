package com.example.cotianapp.ui

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.cotianapp.data.local.TarefaEntity
import com.example.cotianapp.data.model.Prioridade
import com.example.cotianapp.data.model.TipoLista
import com.example.cotianapp.databinding.ItemHabitoBinding
import com.example.cotianapp.databinding.ItemTarefaBinding
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale

class TarefaAdapter(
    private val onToggleConcluida: (TarefaEntity) -> Unit,
    private val onClickEditar: (TarefaEntity) -> Unit,
    private val onAlterarProgressoDelta: (TarefaEntity, Int) -> Unit,
    private val onClickProgressoRapido: (TarefaEntity) -> Unit,
    private val onStartDrag: ((RecyclerView.ViewHolder) -> Unit)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_TAREFA = 0
        private const val VIEW_TYPE_HABITO = 1
    }

    private val listaInterna = mutableListOf<TarefaEntity>()
    private var isDragging = false
    private val formatoData = SimpleDateFormat("dd 'de' MMM", Locale.forLanguageTag("pt-BR"))

    init {
        // Essencial para que cada ViewHolder mantenha sua identidade pelo ID do banco
        // durante o Drag & Drop, eliminando qualquer animação de retorno ao soltar.
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = listaInterna[position].id

    override fun getItemCount(): Int = listaInterna.size

    override fun getItemViewType(position: Int): Int {
        return if (listaInterna[position].tipo == TipoLista.HABITO) VIEW_TYPE_HABITO
        else VIEW_TYPE_TAREFA
    }

    @SuppressLint("NotifyDataSetChanged")
    fun submitList(novaLista: List<TarefaEntity>?) {
        if (isDragging) return
        val listaRecebida = novaLista ?: emptyList()

        // Se os IDs e conteúdos já estão idênticos na mesma ordem (ex: após finalizar um Drag),
        // atualizamos silenciosamente sem disparar re-layout nem animação.
        if (listaInterna.size == listaRecebida.size &&
            listaInterna.indices.all { i ->
                listaInterna[i].id == listaRecebida[i].id &&
                    listaInterna[i].titulo == listaRecebida[i].titulo &&
                    listaInterna[i].concluida == listaRecebida[i].concluida &&
                    listaInterna[i].progresso == listaRecebida[i].progresso &&
                    listaInterna[i].meta == listaRecebida[i].meta &&
                    listaInterna[i].passo == listaRecebida[i].passo &&
                    listaInterna[i].unidade == listaRecebida[i].unidade &&
                    listaInterna[i].prioridade == listaRecebida[i].prioridade &&
                    listaInterna[i].dataLimite == listaRecebida[i].dataLimite &&
                    listaInterna[i].ofensiva == listaRecebida[i].ofensiva
            }
        ) {
            listaInterna.clear()
            listaInterna.addAll(listaRecebida)
            return
        }

        listaInterna.clear()
        listaInterna.addAll(listaRecebida)
        notifyDataSetChanged()
    }

    fun iniciarDrag() {
        isDragging = true
    }

    fun finalizarDrag() {
        isDragging = false
    }

    fun moverItem(from: Int, to: Int) {
        if (from !in listaInterna.indices || to !in listaInterna.indices) return
        if (from < to) {
            for (i in from until to) Collections.swap(listaInterna, i, i + 1)
        } else {
            for (i in from downTo to + 1) Collections.swap(listaInterna, i, i - 1)
        }
        notifyItemMoved(from, to)
    }

    fun obterListaAtual(): List<TarefaEntity> = listaInterna.toList()

    // ─── ViewHolder: Tarefa Pontual ───────────────────────────────────────────
    inner class TarefaViewHolder(private val binding: ItemTarefaBinding) :
        RecyclerView.ViewHolder(binding.root) {

        @SuppressLint("ClickableViewAccessibility")
        fun bind(tarefa: TarefaEntity, ehUltimo: Boolean) {
            binding.textTopico.text = tarefa.titulo

            binding.checkBoxTopico.setOnCheckedChangeListener(null)
            binding.checkBoxTopico.isChecked = tarefa.concluida

            val riscado = tarefa.concluida
            binding.textTopico.paintFlags = if (riscado)
                binding.textTopico.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            else
                binding.textTopico.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            binding.textTopico.alpha = if (riscado) 0.45f else 1f
            binding.textTopico.setTextColor(
                if (riscado) Color.parseColor("#6E8898") else Color.parseColor("#00DBFF")
            )

            binding.checkBoxTopico.setOnClickListener { onToggleConcluida(tarefa) }
            binding.root.setOnClickListener { onClickEditar(tarefa) }

            // Data limite
            if (tarefa.dataLimite != null) {
                binding.textDataLimite.text = formatoData.format(Date(tarefa.dataLimite))
                binding.textDataLimite.visibility = View.VISIBLE
                val hojeInicio = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                binding.textDataLimite.setTextColor(
                    if (tarefa.dataLimite < hojeInicio && !tarefa.concluida)
                        Color.parseColor("#FF5252")
                    else
                        Color.parseColor("#28C7C7")
                )
            } else {
                binding.textDataLimite.visibility = View.GONE
            }

            // Prioridade
            binding.chipPrioridade.text = tarefa.prioridade.label
            binding.chipPrioridade.setTextColor(
                when (tarefa.prioridade) {
                    Prioridade.ALTA -> Color.parseColor("#FF6B6B")
                    Prioridade.MEDIA -> Color.parseColor("#FFB74D")
                    Prioridade.BAIXA -> Color.parseColor("#4DB6AC")
                }
            )

            binding.divisorItem.visibility = if (ehUltimo) View.INVISIBLE else View.VISIBLE

            binding.ivDragHandle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    onStartDrag?.invoke(this)
                }
                false
            }
        }
    }

    // ─── ViewHolder: Hábito Diário ────────────────────────────────────────────
    inner class HabitoViewHolder(private val binding: ItemHabitoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        @SuppressLint("ClickableViewAccessibility", "SetTextI18n")
        fun bind(tarefa: TarefaEntity, ehUltimo: Boolean) {
            binding.textTopico.text = tarefa.titulo

            val meta = (tarefa.meta ?: 1).coerceAtLeast(1)
            val progresso = tarefa.progresso.coerceIn(0, meta)
            val passo = tarefa.passo.coerceAtLeast(1)
            val sufixoUnidade = if (!tarefa.unidade.isNullOrBlank()) " ${tarefa.unidade}" else ""

            // Checkbox rápido para concluir/desmarcar 100% da meta
            binding.checkBoxHabitoRapido.setOnCheckedChangeListener(null)
            binding.checkBoxHabitoRapido.isChecked = tarefa.concluida
            binding.checkBoxHabitoRapido.setOnClickListener {
                onToggleConcluida(tarefa)
            }

            // Ofensiva (Streak)
            if (tarefa.ofensiva > 0) {
                binding.textOfensiva.visibility = View.VISIBLE
                binding.textOfensiva.text = "🔥 ${tarefa.ofensiva}d"
            } else {
                binding.textOfensiva.visibility = View.GONE
            }

            // Se a meta for 1 (hábito simples de Sim/Não), escondemos os botões +/- e mostramos só o status
            val habitoSimples = meta == 1 && tarefa.unidade.isNullOrBlank()
            if (habitoSimples) {
                binding.btnDecrementar.visibility = View.GONE
                binding.btnIncrementar.visibility = View.GONE
                binding.progressBar.visibility = View.GONE
                binding.textProgresso.text = if (tarefa.concluida) "Feito" else "Hoje"
            } else {
                binding.btnDecrementar.visibility = View.VISIBLE
                binding.btnIncrementar.visibility = View.VISIBLE
                binding.progressBar.visibility = View.VISIBLE
                binding.textProgresso.text = "$progresso/$meta$sufixoUnidade"

                val percentual = ((progresso.toFloat() / meta.toFloat()) * 100).toInt().coerceIn(0, 100)
                binding.progressBar.progress = percentual
            }

            if (tarefa.concluida) {
                binding.textTopico.paintFlags = binding.textTopico.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.textTopico.alpha = 0.55f
                binding.textTopico.setTextColor(Color.parseColor("#4DB6AC"))
                binding.textProgresso.setTextColor(Color.parseColor("#4DB6AC"))
            } else {
                binding.textTopico.paintFlags = binding.textTopico.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.textTopico.alpha = 1f
                binding.textTopico.setTextColor(Color.parseColor("#00DBFF"))
                binding.textProgresso.setTextColor(Color.parseColor("#00DBFF"))
            }

            // Botão (-) diminui pelo passo configurado
            binding.btnDecrementar.isEnabled = progresso > 0
            binding.btnDecrementar.alpha = if (progresso > 0) 1f else 0.35f
            binding.btnDecrementar.setOnClickListener {
                onAlterarProgressoDelta(tarefa, -passo)
            }

            // Botão (+) soma pelo passo configurado; segurar apertado conclui 100%
            binding.btnIncrementar.isEnabled = progresso < meta
            binding.btnIncrementar.alpha = if (progresso < meta) 1f else 0.35f
            binding.btnIncrementar.setOnClickListener {
                onAlterarProgressoDelta(tarefa, passo)
            }
            binding.btnIncrementar.setOnLongClickListener {
                onToggleConcluida(tarefa)
                true
            }

            // Clicar no badge "1/4" abre o painel de progresso rápido (+1, +5, +10, 50%, 100%, valor exato)
            binding.textProgresso.setOnClickListener {
                onClickProgressoRapido(tarefa)
            }

            binding.root.setOnClickListener { onClickEditar(tarefa) }
            binding.divisorItem.visibility = if (ehUltimo) View.INVISIBLE else View.VISIBLE

            binding.ivDragHandle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    onStartDrag?.invoke(this)
                }
                false
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_HABITO) {
            HabitoViewHolder(
                ItemHabitoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        } else {
            TarefaViewHolder(
                ItemTarefaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = listaInterna[position]
        val ehUltimo = position == listaInterna.lastIndex
        when (holder) {
            is TarefaViewHolder -> holder.bind(item, ehUltimo)
            is HabitoViewHolder -> holder.bind(item, ehUltimo)
        }
    }
}
