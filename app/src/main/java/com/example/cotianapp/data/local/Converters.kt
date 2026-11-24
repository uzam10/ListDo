package com.example.cotianapp.data.local

import androidx.room.TypeConverter
import com.example.cotianapp.data.model.Prioridade
import com.example.cotianapp.data.model.TipoLista

class Converters {
    @TypeConverter
    fun fromPrioridade(prioridade: Prioridade?): String {
        return prioridade?.name ?: Prioridade.MEDIA.name
    }

    @TypeConverter
    fun toPrioridade(value: String?): Prioridade {
        return try {
            if (value != null) Prioridade.valueOf(value) else Prioridade.MEDIA
        } catch (e: IllegalArgumentException) {
            Prioridade.MEDIA
        }
    }

    @TypeConverter
    fun fromTipoLista(tipo: TipoLista?): String {
        return tipo?.name ?: TipoLista.TAREFA.name
    }

    @TypeConverter
    fun toTipoLista(value: String?): TipoLista {
        return try {
            if (value != null) TipoLista.valueOf(value) else TipoLista.TAREFA
        } catch (e: IllegalArgumentException) {
            TipoLista.TAREFA
        }
    }
}
