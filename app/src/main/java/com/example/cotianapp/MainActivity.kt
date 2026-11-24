package com.example.cotianapp

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.cotianapp.data.local.TarefaEntity
import com.example.cotianapp.data.model.Prioridade
import com.example.cotianapp.data.model.TipoLista
import com.example.cotianapp.databinding.ActivityMainBinding
import com.example.cotianapp.databinding.DialogProgressoRapidoBinding
import com.example.cotianapp.databinding.DialogTarefaBinding
import com.example.cotianapp.ui.ListaTarefasFragment
import com.example.cotianapp.ui.TarefaViewModel
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    val viewModel: TarefaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurarEspacamentoTela()
        configurarNavegacaoAbas()
        configurarBotoes()
    }

    override fun onResume() {
        super.onResume()
        // Garante que se passar da meia-noite com o app aberto ou minimizado, os hábitos zerem automaticamente
        viewModel.verificarResetMeiaNoite()
    }

    private fun configurarEspacamentoTela() {
        val densidade = resources.displayMetrics.density
        val extraTop = (18 * densidade).toInt()
        val extraBottom = (16 * densidade).toInt()
        val margemFabBase = (28 * densidade).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(binding.coordinatorRoot) { _, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())

            binding.containerPrincipal.updatePadding(
                top = insets.top + extraTop,
                bottom = insets.bottom + extraBottom
            )

            binding.fabAdicionar.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = insets.bottom + margemFabBase
            }

            windowInsets
        }
    }

    private fun configurarNavegacaoAbas() {
        val tipos = listOf(TipoLista.TAREFA, TipoLista.HABITO)

        binding.viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = tipos.size
            override fun createFragment(position: Int): Fragment =
                ListaTarefasFragment.novaInstancia(tipos[position])
        }

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = tipos[position].tituloAba
        }.attach()

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                val ehHabito = position == 1
                binding.fabAdicionar.text = if (ehHabito) "Novo Hábito" else "Nova Tarefa"
                binding.btnResetarHabitos.visibility = if (ehHabito) View.VISIBLE else View.GONE
            }
        })
    }

    private fun configurarBotoes() {
        binding.fabAdicionar.setOnClickListener {
            val tipo = if (binding.viewPager.currentItem == 0) TipoLista.TAREFA else TipoLista.HABITO
            exibirDialogTarefa(tarefaParaEdicao = null, tipoLista = tipo)
        }

        binding.btnResetarHabitos.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Zerar hábitos de hoje?")
                .setMessage("Todos os hábitos voltarão para 0 no dia de hoje (suas ofensivas serão mantidas). Os hábitos também zeram sozinhos toda meia-noite.")
                .setPositiveButton("Zerar hoje") { _, _ ->
                    viewModel.resetarTodosHabitosDoDia()
                    Snackbar.make(binding.root, "Hábitos de hoje zerados!", Snackbar.LENGTH_SHORT)
                        .setTextColor(Color.parseColor("#00DBFF"))
                        .show()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    fun exibirDialogProgressoRapido(habito: TarefaEntity) {
        val dialogBinding = DialogProgressoRapidoBinding.inflate(layoutInflater)
        val meta = (habito.meta ?: 1).coerceAtLeast(1)
        val sufixo = if (!habito.unidade.isNullOrBlank()) " ${habito.unidade}" else ""

        dialogBinding.inputLayoutProgressoManual.hint = "Progresso atual (Meta: $meta$sufixo)"
        dialogBinding.editProgressoManual.setText(habito.progresso.toString())

        val alerta = MaterialAlertDialogBuilder(this)
            .setTitle(habito.titulo)
            .setView(dialogBinding.root)
            .setPositiveButton("Salvar") { _, _ ->
                val digitado = dialogBinding.editProgressoManual.text?.toString()?.trim()?.toIntOrNull()
                if (digitado != null) {
                    viewModel.definirProgresso(habito, digitado)
                }
            }
            .setNegativeButton("Fechar", null)
            .create()

        dialogBinding.chipMais1.setOnClickListener {
            viewModel.alterarProgressoPorDelta(habito, 1)
            alerta.dismiss()
        }
        dialogBinding.chipMais5.setOnClickListener {
            viewModel.alterarProgressoPorDelta(habito, 5)
            alerta.dismiss()
        }
        dialogBinding.chipMais10.setOnClickListener {
            viewModel.alterarProgressoPorDelta(habito, 10)
            alerta.dismiss()
        }
        dialogBinding.chipMetade.setOnClickListener {
            val metade = (meta / 2).coerceAtLeast(1)
            viewModel.definirProgresso(habito, (habito.progresso + metade).coerceAtMost(meta))
            alerta.dismiss()
        }
        dialogBinding.chipConcluirTudo.setOnClickListener {
            viewModel.definirProgresso(habito, meta)
            alerta.dismiss()
        }
        dialogBinding.chipZerar.setOnClickListener {
            viewModel.definirProgresso(habito, 0)
            alerta.dismiss()
        }

        alerta.show()
    }

    fun exibirDialogTarefa(tarefaParaEdicao: TarefaEntity?, tipoLista: TipoLista) {
        val dialogBinding = DialogTarefaBinding.inflate(layoutInflater)
        var dataLimiteSelecionada: Long? = tarefaParaEdicao?.dataLimite
        val formatoData = SimpleDateFormat("dd 'de' MMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

        if (tipoLista == TipoLista.TAREFA) {
            dialogBinding.containerPrioridade.visibility = View.VISIBLE
            dialogBinding.containerDataLimite.visibility = View.VISIBLE

            fun atualizarBotaoData() {
                val d = dataLimiteSelecionada
                if (d != null) {
                    dialogBinding.btnSelecionarData.text = formatoData.format(Date(d))
                    dialogBinding.btnLimparData.visibility = View.VISIBLE
                } else {
                    dialogBinding.btnSelecionarData.text = "Definir data limite"
                    dialogBinding.btnLimparData.visibility = View.GONE
                }
            }

            atualizarBotaoData()

            dialogBinding.btnSelecionarData.setOnClickListener {
                val picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Selecione a data limite")
                    .setSelection(dataLimiteSelecionada ?: MaterialDatePicker.todayInUtcMilliseconds())
                    .build()
                picker.addOnPositiveButtonClickListener { selection ->
                    dataLimiteSelecionada = selection
                    atualizarBotaoData()
                }
                picker.show(supportFragmentManager, "DATE_PICKER")
            }

            dialogBinding.btnLimparData.setOnClickListener {
                dataLimiteSelecionada = null
                atualizarBotaoData()
            }
        } else {
            dialogBinding.containerMeta.visibility = View.VISIBLE
            dialogBinding.containerPrioridade.visibility = View.GONE
            dialogBinding.containerDataLimite.visibility = View.GONE

            // Presets rápidos de hábitos
            dialogBinding.chipPresetSimples.setOnClickListener {
                dialogBinding.editMeta.setText("1")
                dialogBinding.editPasso.setText("1")
                dialogBinding.editUnidade.setText("")
            }
            dialogBinding.chipPresetAgua.setOnClickListener {
                dialogBinding.editMeta.setText("2000")
                dialogBinding.editPasso.setText("250")
                dialogBinding.editUnidade.setText("ml")
            }
            dialogBinding.chipPresetLeitura.setOnClickListener {
                dialogBinding.editMeta.setText("20")
                dialogBinding.editPasso.setText("5")
                dialogBinding.editUnidade.setText("pág")
            }
            dialogBinding.chipPresetTreino.setOnClickListener {
                dialogBinding.editMeta.setText("30")
                dialogBinding.editPasso.setText("10")
                dialogBinding.editUnidade.setText("min")
            }

            if (tarefaParaEdicao != null) {
                dialogBinding.editMeta.setText((tarefaParaEdicao.meta ?: 1).toString())
                dialogBinding.editPasso.setText(tarefaParaEdicao.passo.toString())
                dialogBinding.editUnidade.setText(tarefaParaEdicao.unidade.orEmpty())
            } else {
                dialogBinding.editMeta.setText("1")
                dialogBinding.editPasso.setText("1")
            }
        }

        tarefaParaEdicao?.let {
            dialogBinding.editTitulo.setText(it.titulo)
            if (tipoLista == TipoLista.TAREFA) {
                when (it.prioridade) {
                    Prioridade.ALTA -> dialogBinding.chipAlta.isChecked = true
                    Prioridade.MEDIA -> dialogBinding.chipMedia.isChecked = true
                    Prioridade.BAIXA -> dialogBinding.chipBaixa.isChecked = true
                }
            }
        }

        val tituloDialog = when {
            tarefaParaEdicao == null && tipoLista == TipoLista.TAREFA -> "Nova Tarefa"
            tarefaParaEdicao == null -> "Novo Hábito"
            tipoLista == TipoLista.TAREFA -> "Editar Tarefa"
            else -> "Editar Hábito"
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(tituloDialog)
            .setView(dialogBinding.root)
            .setPositiveButton(if (tarefaParaEdicao == null) "Adicionar" else "Salvar") { _, _ ->
                val titulo = dialogBinding.editTitulo.text?.toString()?.trim().orEmpty()
                if (titulo.isEmpty()) return@setPositiveButton

                if (tipoLista == TipoLista.TAREFA) {
                    val prioridade = when {
                        dialogBinding.chipAlta.isChecked -> Prioridade.ALTA
                        dialogBinding.chipBaixa.isChecked -> Prioridade.BAIXA
                        else -> Prioridade.MEDIA
                    }
                    viewModel.adicionarOuAtualizar(
                        id = tarefaParaEdicao?.id ?: 0L,
                        titulo = titulo,
                        prioridade = prioridade,
                        tipo = TipoLista.TAREFA,
                        dataLimite = dataLimiteSelecionada,
                        meta = null
                    )
                } else {
                    val meta = dialogBinding.editMeta.text?.toString()?.trim()?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val passo = dialogBinding.editPasso.text?.toString()?.trim()?.toIntOrNull()?.coerceIn(1, meta) ?: 1
                    val unidade = dialogBinding.editUnidade.text?.toString()?.trim()
                    viewModel.adicionarOuAtualizar(
                        id = tarefaParaEdicao?.id ?: 0L,
                        titulo = titulo,
                        prioridade = Prioridade.MEDIA,
                        tipo = TipoLista.HABITO,
                        dataLimite = null,
                        meta = meta,
                        passo = passo,
                        unidade = unidade
                    )
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
