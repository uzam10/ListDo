package com.example.cotianapp.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cotianapp.MainActivity
import com.example.cotianapp.R
import com.example.cotianapp.data.model.TipoLista
import com.example.cotianapp.databinding.FragmentListaTarefasBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ListaTarefasFragment : Fragment() {

    private var _binding: FragmentListaTarefasBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TarefaViewModel by lazy {
        ViewModelProvider(requireActivity())[TarefaViewModel::class.java]
    }
    private lateinit var adapter: TarefaAdapter
    private lateinit var itemTouchHelper: ItemTouchHelper
    private lateinit var tipoLista: TipoLista

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tipoNome = arguments?.getString(ARG_TIPO) ?: TipoLista.TAREFA.name
        tipoLista = TipoLista.valueOf(tipoNome)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentListaTarefasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarRecyclerView()
        configurarObservadores()
    }

    private fun configurarRecyclerView() {
        adapter = TarefaAdapter(
            onToggleConcluida = { tarefa -> viewModel.alternarConclusao(tarefa) },
            onClickEditar = { tarefa ->
                (activity as? MainActivity)?.exibirDialogTarefa(tarefa, tipoLista)
            },
            onAlterarProgressoDelta = { tarefa, delta ->
                viewModel.alterarProgressoPorDelta(tarefa, delta)
            },
            onClickProgressoRapido = { tarefa ->
                (activity as? MainActivity)?.exibirDialogProgressoRapido(tarefa)
            },
            onStartDrag = { viewHolder ->
                itemTouchHelper.startDrag(viewHolder)
            }
        )

        binding.recyclerViewTarefas.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@ListaTarefasFragment.adapter
            // Desativa completamente animações do ItemAnimator para que o Drag & Drop
            // não sofra interferência de animações residuais ao soltar o item.
            itemAnimator = null
        }

        val touchCallback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun isLongPressDragEnabled(): Boolean = true

            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float = 0.45f

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                if (from != RecyclerView.NO_POSITION && to != RecyclerView.NO_POSITION) {
                    adapter.moverItem(from, to)
                    return true
                }
                return false
            }

            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                    adapter.iniciarDrag()
                    viewHolder.itemView.apply {
                        setBackgroundColor(Color.parseColor("#222836"))
                        scaleX = 1.02f
                        scaleY = 1.02f
                        alpha = 0.95f
                    }
                }
            }

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                viewHolder.itemView.apply {
                    setBackgroundColor(Color.TRANSPARENT)
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                }
                val novaOrdem = adapter.obterListaAtual()
                adapter.finalizarDrag()
                // Atualiza a visibilidade dos divisores após mover o último item
                adapter.notifyItemRangeChanged(0, novaOrdem.size)
                viewModel.reordenar(novaOrdem)
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val pos = viewHolder.bindingAdapterPosition
                val lista = adapter.obterListaAtual()
                if (pos != RecyclerView.NO_POSITION && pos < lista.size) {
                    val excluido = lista[pos]
                    viewModel.excluir(excluido)
                    Snackbar.make(binding.root, "Item removido", Snackbar.LENGTH_LONG)
                        .setAction("DESFAZER") { viewModel.restaurar(excluido) }
                        .setActionTextColor(Color.parseColor("#00DBFF"))
                        .show()
                }
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    val itemView = viewHolder.itemView
                    val fundo = ColorDrawable(Color.parseColor("#C62828"))
                    val icone = ContextCompat.getDrawable(requireContext(), R.drawable.outline_delete_24)

                    if (icone != null && dX != 0f) {
                        val margem = (itemView.height - icone.intrinsicHeight) / 2
                        val topo = itemView.top + margem
                        val base = topo + icone.intrinsicHeight

                        if (dX > 0) {
                            val esq = itemView.left + margem
                            val dir = esq + icone.intrinsicWidth
                            icone.setBounds(esq, topo, dir, base)
                            fundo.setBounds(itemView.left, itemView.top, itemView.left + dX.toInt(), itemView.bottom)
                        } else {
                            val dir = itemView.right - margem
                            val esq = dir - icone.intrinsicWidth
                            icone.setBounds(esq, topo, dir, base)
                            fundo.setBounds(itemView.right + dX.toInt(), itemView.top, itemView.right, itemView.bottom)
                        }
                        fundo.draw(c)
                        icone.draw(c)
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        itemTouchHelper = ItemTouchHelper(touchCallback)
        itemTouchHelper.attachToRecyclerView(binding.recyclerViewTarefas)
    }

    private fun configurarObservadores() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.obterTarefasPorTipo(tipoLista).collect { lista ->
                    adapter.submitList(lista)
                    atualizarEmptyState(lista.isEmpty())
                }
            }
        }
    }

    private fun atualizarEmptyState(estaVazio: Boolean) {
        binding.recyclerViewTarefas.visibility = if (estaVazio) View.GONE else View.VISIBLE
        binding.containerEmptyState.visibility = if (estaVazio) View.VISIBLE else View.GONE
        if (estaVazio) {
            if (tipoLista == TipoLista.TAREFA) {
                binding.textEmptyTitulo.text = "Tudo limpo por aqui!"
                binding.textEmptySubtitulo.text = "Toque no botão abaixo para adicionar sua primeira tarefa pontual."
            } else {
                binding.textEmptyTitulo.text = "Nenhum hábito cadastrado!"
                binding.textEmptySubtitulo.text = "Crie uma meta diária e transforme a sua rotina."
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_TIPO = "arg_tipo"

        fun novaInstancia(tipo: TipoLista): ListaTarefasFragment {
            return ListaTarefasFragment().apply {
                arguments = Bundle().apply { putString(ARG_TIPO, tipo.name) }
            }
        }
    }
}
