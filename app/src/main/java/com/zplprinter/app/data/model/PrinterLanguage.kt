package com.zplprinter.app.data.model

import androidx.annotation.StringRes
import com.zplprinter.app.R

/** Lenguaje de comandos que entiende la impresora conectada. */
enum class PrinterLanguage(@StringRes val labelRes: Int) {
    ZPL(R.string.lang_zpl),
    TSPL(R.string.lang_tspl),
}
