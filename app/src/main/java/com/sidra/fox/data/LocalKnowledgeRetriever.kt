package com.sidra.fox.data

import java.text.Normalizer
import kotlin.math.ln

/** Offline BM25 retrieval over indexed document chunks; results always retain their source citation. */
class LocalKnowledgeRetriever(private val dao: SidraDao) {
    data class SourceText(val sourceName: String, val text: String, val pageNumber: Int? = null)
    data class Match(
        val chunkId: String,
        val sourceName: String,
        val pageNumber: Int?,
        val text: String,
        val score: Double
    )

    suspend fun indexDocument(
        documentId: String,
        projectId: String,
        sourceName: String,
        pages: List<SourceText>
    ): Int {
        require(documentId.isNotBlank() && sourceName.isNotBlank()) { "بيانات المستند غير مكتملة." }
        require(pages.isNotEmpty()) { "المستند لا يحتوي على نص قابل للفهرسة." }
        require(pages.sumOf { it.text.length } <= MAX_DOCUMENT_CHARS) { "المستند أكبر من الحد المسموح للفهرسة في عملية واحدة." }
        dao.deleteKnowledgeDocumentChunks(documentId, projectId)
        val now = System.currentTimeMillis()
        val chunks = buildList {
            var ordinal = 0
            pages.forEach { page ->
                splitText(page.text).forEach { text ->
                    val terms = tokenize(text)
                    if (terms.isNotEmpty()) {
                        add(
                            KnowledgeChunkEntity(
                                id = "$documentId:$ordinal",
                                documentId = documentId,
                                projectId = projectId,
                                sourceName = page.sourceName.ifBlank { sourceName },
                                pageNumber = page.pageNumber,
                                ordinal = ordinal++,
                                text = text,
                                tokenCount = terms.size,
                                createdAt = now
                            )
                        )
                    }
                }
            }
        }
        if (chunks.isNotEmpty()) dao.insertKnowledgeChunks(chunks)
        return chunks.size
    }

    suspend fun search(query: String, projectId: String, limit: Int = 6): List<Match> {
        require(query.isNotBlank()) { "اكتب عبارة للبحث داخل الملفات." }
        val safeLimit = limit.coerceIn(1, 20)
        val queryTerms = tokenize(query).distinct()
        if (queryTerms.isEmpty()) return emptyList()
        val documents = dao.knowledgeChunksForScope(projectId)
        if (documents.isEmpty()) return emptyList()

        val tokenized = documents.map { it to tokenize(it.text) }
        val averageLength = tokenized.sumOf { it.second.size }.toDouble() / tokenized.size.coerceAtLeast(1)
        val documentFrequency = queryTerms.associateWith { term -> tokenized.count { (_, terms) -> term in terms } }
        return tokenized.mapNotNull { (chunk, terms) ->
            if (terms.isEmpty()) return@mapNotNull null
            val frequencies = terms.groupingBy { it }.eachCount()
            var score = 0.0
            queryTerms.forEach { term ->
                val frequency = frequencies[term] ?: 0
                if (frequency > 0) {
                    val df = documentFrequency[term] ?: 0
                    val idf = ln(1.0 + (tokenized.size - df + 0.5) / (df + 0.5))
                    val denominator = frequency + K1 * (1.0 - B + B * terms.size / averageLength.coerceAtLeast(1.0))
                    score += idf * (frequency * (K1 + 1.0)) / denominator
                }
            }
            if (score <= 0.0) null else Match(chunk.id, chunk.sourceName, chunk.pageNumber, chunk.text, score)
        }.sortedByDescending { it.score }.take(safeLimit)
    }

    private fun splitText(raw: String): List<String> {
        val normalized = raw.replace('\u0000', ' ').replace(Regex("[\\t ]+"), " ").trim()
        if (normalized.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        var start = 0
        while (start < normalized.length) {
            var end = (start + CHUNK_CHARS).coerceAtMost(normalized.length)
            if (end < normalized.length) {
                val boundary = normalized.lastIndexOfAny(charArrayOf('.', '!', '?', '؟', '۔', '\n', ' '), end)
                if (boundary > start + CHUNK_CHARS / 2) end = boundary + 1
            }
            val piece = normalized.substring(start, end).trim()
            if (piece.isNotEmpty()) result += piece
            start = end.coerceAtLeast(start + 1)
        }
        return result
    }

    private fun tokenize(text: String): List<String> {
        val normalized = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFKC)
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ى', 'ي').replace('ة', 'ه')
            .replace(Regex("[ًٌٍَُِّْـ]"), "")
        return TOKEN_REGEX.findAll(normalized).map { it.value }.filter { it.length > 1 }.toList()
    }

    companion object {
        private const val CHUNK_CHARS = 900
        private const val MAX_DOCUMENT_CHARS = 8_000_000
        private const val K1 = 1.5
        private const val B = 0.75
        private val TOKEN_REGEX = Regex("[\\p{L}\\p{N}]+")
    }
}
