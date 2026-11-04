package com.danieltifui.punga.domain.model

import java.time.YearMonth

// Un extras păstrat în aplicație: luna și textul exact citit din PDF
data class StoredStatement(
    val month: YearMonth,
    val fileName: String?,
    val rawText: String
)
