package com.example.data.repository

import com.example.data.local.DraftDao
import com.example.data.local.DraftEntity
import com.example.security.DraftCipher
import com.example.security.EncryptionError
import com.example.security.TextCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

object TextMetrics {
    fun charCount(text: String): Int = text.length

    fun wordCount(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun lineCount(text: String): Int {
        if (text.isEmpty()) return 1
        return text.count { it == '\n' } + 1
    }

    fun deriveTitle(text: String): String {
        val firstLine = text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
        return when {
            firstLine.isEmpty() -> "—"
            firstLine.length > 48 -> firstLine.take(48).trimEnd() + "…"
            else -> firstLine
        }
    }
}

class DraftRepository(
    private val draftDao: DraftDao,
    private val cipher: TextCipher = DraftCipher,
) {
    private val _encryptionError = MutableStateFlow<EncryptionError?>(null)
    val encryptionError: StateFlow<EncryptionError?> = _encryptionError.asStateFlow()

    val allDrafts: Flow<List<DraftEntity>> = draftDao.observeAllDrafts()
        .map { list -> list.map(::decryptEntity) }

    fun clearEncryptionError() {
        _encryptionError.value = null
    }

    suspend fun getActiveDraft(): DraftEntity? = draftDao.getActiveDraft()?.let(::decryptEntity)

    suspend fun getDraftById(id: Long): DraftEntity? = draftDao.getDraftById(id)?.let(::decryptEntity)

    suspend fun saveActiveDraft(currentDraftId: Long?, content: String): Long? {
        if (content.isEmpty() && currentDraftId == null) return null
        val encryptedPair = encryptTitleAndContent(TextMetrics.deriveTitle(content), content)
            ?: return null
        val (encryptedTitle, encryptedContent) = encryptedPair

        val now = System.currentTimeMillis()
        val existing = if (currentDraftId != null) draftDao.getDraftById(currentDraftId) else null

        return if (existing != null) {
            val updated = existing.copy(
                title = encryptedTitle,
                content = encryptedContent,
                charCount = TextMetrics.charCount(content),
                wordCount = TextMetrics.wordCount(content),
                updatedAt = now,
                isActive = true,
            )
            draftDao.clearActiveFlags()
            draftDao.updateDraft(updated)
            existing.id
        } else {
            if (content.isEmpty()) return null
            draftDao.clearActiveFlags()
            draftDao.insertDraft(
                DraftEntity(
                    title = encryptedTitle,
                    content = encryptedContent,
                    charCount = TextMetrics.charCount(content),
                    wordCount = TextMetrics.wordCount(content),
                    createdAt = now,
                    updatedAt = now,
                    isActive = true,
                )
            )
        }
    }

    suspend fun saveExternalCapturedDraft(
        currentDraftId: Long?,
        content: String,
        sourcePackage: String,
        sourceAppLabel: String,
    ): Long? {
        if (content.isBlank()) return null
        val encryptedPair = encryptTitleAndContent(TextMetrics.deriveTitle(content), content)
            ?: return null
        val (encryptedTitle, encryptedContent) = encryptedPair

        val now = System.currentTimeMillis()
        val existing = if (currentDraftId != null) draftDao.getDraftById(currentDraftId) else null

        return if (existing != null && existing.sourcePackage == sourcePackage) {
            val updated = existing.copy(
                title = encryptedTitle,
                content = encryptedContent,
                charCount = TextMetrics.charCount(content),
                wordCount = TextMetrics.wordCount(content),
                updatedAt = now,
                sourceAppLabel = sourceAppLabel,
            )
            draftDao.updateDraft(updated)
            existing.id
        } else {
            draftDao.insertDraft(
                DraftEntity(
                    title = encryptedTitle,
                    content = encryptedContent,
                    charCount = TextMetrics.charCount(content),
                    wordCount = TextMetrics.wordCount(content),
                    createdAt = now,
                    updatedAt = now,
                    isActive = false,
                    sourcePackage = sourcePackage,
                    sourceAppLabel = sourceAppLabel,
                )
            )
        }
    }

    suspend fun saveSnapshot(content: String, markActive: Boolean = false): Long? {
        if (content.isBlank()) return null
        val encryptedPair = encryptTitleAndContent(TextMetrics.deriveTitle(content), content)
            ?: return null
        val (encryptedTitle, encryptedContent) = encryptedPair

        val now = System.currentTimeMillis()
        if (markActive) draftDao.clearActiveFlags()
        return draftDao.insertDraft(
            DraftEntity(
                title = encryptedTitle,
                content = encryptedContent,
                charCount = TextMetrics.charCount(content),
                wordCount = TextMetrics.wordCount(content),
                createdAt = now,
                updatedAt = now,
                isActive = markActive,
            )
        )
    }

    suspend fun startNewDraftSession() {
        draftDao.clearActiveFlags()
    }

    suspend fun selectDraftAsActive(id: Long): DraftEntity? {
        val draft = draftDao.getDraftById(id) ?: return null
        draftDao.setActiveDraft(id)
        return decryptEntity(draft.copy(isActive = true))
    }

    suspend fun restoreDraft(draft: DraftEntity): Long? {
        val encryptedPair = encryptTitleAndContent(draft.title, draft.content) ?: return null
        return draftDao.insertDraft(
            draft.copy(
                title = encryptedPair.first,
                content = encryptedPair.second,
            )
        )
    }

    suspend fun togglePinned(id: Long, pinned: Boolean) {
        draftDao.setPinned(id, pinned, System.currentTimeMillis())
    }

    suspend fun deleteDraft(id: Long) {
        draftDao.deleteDraftById(id)
    }

    suspend fun deleteUnpinnedInactiveDrafts() {
        draftDao.deleteUnpinnedInactiveDrafts()
    }

    suspend fun deleteExpiredDrafts(retentionMillis: Long) {
        if (retentionMillis <= 0L) return
        val cutoff = System.currentTimeMillis() - retentionMillis
        draftDao.deleteExpiredUnpinnedDrafts(cutoff)
    }

    private fun encryptTitleAndContent(title: String, content: String): Pair<String, String>? {
        val titleResult = cipher.encrypt(title)
        val encryptedTitle = titleResult.getOrElse { error ->
            reportEncryptionError(error)
            return null
        }
        val contentResult = cipher.encrypt(content)
        val encryptedContent = contentResult.getOrElse { error ->
            reportEncryptionError(error)
            return null
        }
        return encryptedTitle to encryptedContent
    }

    private fun reportEncryptionError(error: Throwable) {
        _encryptionError.value = EncryptionError(
            timestamp = System.currentTimeMillis(),
            detail = error.message,
        )
    }

    private fun decryptEntity(draft: DraftEntity): DraftEntity {
        val title = cipher.decrypt(draft.title).getOrElse { error ->
            reportEncryptionError(error)
            "—"
        }
        val content = cipher.decrypt(draft.content).getOrElse { error ->
            reportEncryptionError(error)
            ""
        }
        return draft.copy(
            title = title,
            content = content,
        )
    }
}
