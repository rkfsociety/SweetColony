package com.rkfsociety.sweetcolony

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Регрессионная защита процедурной генерации картин: детерминизм по уровню,
 * допустимые индексы палитры, наличие сахара и различимость картин уровней.
 * Добавлен после расширения набора мотивов (леденец) в Pictures.motifs.
 */
class PicturesMotifsGuardTest {
    @Test
    fun sameLevelAlwaysProducesSamePicture() {
        for (level in listOf(1, 2, 7, 13, 30)) {
            val first = Pictures.generate(level)
            val second = Pictures.generate(level)
            assertTrue(
                "Уровень $level: два вызова generate() должны совпадать",
                first.contentDeepEquals(second),
            )
        }
    }

    @Test
    fun cellsStoreOnlyEmptyOrValidPaletteIndices() {
        for (level in 1..30) {
            for (row in Pictures.generate(level)) {
                for (cell in row) {
                    assertTrue(
                        "Уровень $level: недопустимая клетка $cell",
                        cell == -1 || cell in levelPalette.indices,
                    )
                }
            }
        }
    }

    @Test
    fun pictureIsNotEmptyAndNeighbourLevelsDiffer() {
        for (level in 1..30) {
            val grid = Pictures.generate(level)
            assertTrue(
                "Уровень $level: картина без сахара",
                grid.any { row -> row.any { it != -1 } },
            )
        }
        assertFalse(
            "Уровни 1 и 2 должны давать разные картины",
            Pictures.generate(1).contentDeepEquals(Pictures.generate(2)),
        )
    }
}
