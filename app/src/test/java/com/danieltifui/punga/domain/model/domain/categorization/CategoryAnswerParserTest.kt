package com.danieltifui.punga.domain.model.domain.categorization

import com.danieltifui.punga.domain.categorization.CategoryAnswerParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryAnswerParserTest {

    private val categories = listOf("Magazine locale", "Combustibil", "Altele")

    @Test
    fun exactAnswer_isAccepted() {
        assertEquals("Combustibil", CategoryAnswerParser.match("Combustibil", categories))
    }

    @Test
    fun answerWithQuotesAndDot_isCleaned() {
        assertEquals("Magazine locale", CategoryAnswerParser.match("\"magazine locale\".", categories))
    }

    @Test
    fun sentenceContainingCategory_isAccepted() {
        assertEquals("Combustibil", CategoryAnswerParser.match("Categoria este Combustibil.", categories))
    }

    @Test
    fun unknownAnswer_isNull() {
        assertNull(CategoryAnswerParser.match("Nu știu", categories))
        assertNull(CategoryAnswerParser.match("", categories))
    }
}