package com.rkfsociety.sweetcolony

/**
 * Итог уровня по собранному сахару — данные для карточек победы и поражения.
 * Чистая модель без зависимостей от Android и Compose: покрыта юнит-тестами.
 */
class SugarResult private constructor(
    /** Всего сахара на уровне (не меньше 1 — защита от деления на ноль). */
    val total: Int,
    /** Сколько сахара реально собрано к моменту подсчёта итога. */
    val collected: Int,
) {
    /** Доля собранного сахара в диапазоне [0, 1]. */
    val fraction: Float get() = collected.toFloat() / total

    companion object {
        /**
         * Считает итог: всего сахара и остаток берутся из состояния уровня;
         * собранное зажимается в [0, total], чтобы карточка никогда не
         * показывала невозможных чисел при любом состоянии симуляции.
         */
        fun of(totalSugar: Int, sugarLeft: Int): SugarResult {
            val safeTotal = totalSugar.coerceAtLeast(1)
            val collected = (safeTotal - sugarLeft).coerceIn(0, safeTotal)
            return SugarResult(safeTotal, collected)
        }
    }
}
