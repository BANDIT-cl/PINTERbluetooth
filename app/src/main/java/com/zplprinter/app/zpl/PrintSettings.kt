package com.zplprinter.app.zpl

import androidx.annotation.StringRes
import com.zplprinter.app.R

/** Modo de sensor de medio (^MN): cómo detecta la impresora el borde de cada etiqueta. */
enum class MediaType(@StringRes val labelRes: Int, val zplChar: Char) {
    GAP(R.string.media_gap, 'Y'),
    CONTINUOUS(R.string.media_continuous, 'N'),
    BLACK_MARK(R.string.media_black_mark, 'M'),
}

/**
 * Ajustes de trabajo de impresión (no son parte del diseño de la etiqueta):
 * copias, velocidad, oscuridad y tipo de papel. Nulo en velocidad/oscuridad
 * significa "usar el valor que ya tenga la impresora", sin emitir el comando.
 */
data class PrintSettings(
    val copies: Int = 1,
    val printSpeed: Int? = null,
    val darkness: Int? = null,
    val mediaType: MediaType = MediaType.GAP,
)
