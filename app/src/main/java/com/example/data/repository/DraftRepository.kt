package com.example.data.repository

import com.example.data.local.DraftDao
import com.example.data.local.DraftEntity
import com.example.security.DraftCipher
import kotlinx.coroutines.flow.Flow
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

class DraftRepository(private val draftDao: DraftDao) {
    val allDrafts: Flow<List<DraftEntity>> = draftDao.observeAllDrafts()
        .map { list -> list.map(::decryptEntity) }

    suspend fun getActiveDraft(): DraftEntity? = draftDao.getActiveDraft()?.let(::decryptEntity)

    suspend fun getDraftById(id: Long): DraftEntity? = draftDao.getDraftById(id)?.let(::decryptEntity)

    suspend fun saveActiveDraft(currentDraftId: Long?, content: String): Long? {
        if (content.isEmpty() && currentDraftId == null) return null
        val now = System.currentTimeMillis()
        val existing = if (currentDraftId != null) draftDao.getDraftById(currentDraftId) else null
        val encryptedTitle = DraftCipher.encrypt(TextMetrics.deriveTitle(content))
        val encryptedContent = DraftCipher.encrypt(content)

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
        val now = System.currentTimeMillis()
        val existing = if (currentDraftId != null) draftDao.getDraftById(currentDraftId) else null
        val encryptedTitle = DraftCipher.encrypt(TextMetrics.deriveTitle(content))
        val encryptedContent = DraftCipher.encrypt(content)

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
        val now = System.currentTimeMillis()
        if (markActive) draftDao.clearActiveFlags()
        return draftDao.insertDraft(
            DraftEntity(
                title = DraftCipher.encrypt(TextMetrics.deriveTitle(content)),
                content = DraftCipher.encrypt(content),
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

    suspend fun restoreDraft(draft: DraftEntity): Long {
        return draftDao.insertDraft(encryptEntity(draft))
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

    private fun encryptEntity(draft: DraftEntity): DraftEntity = draft.copy(
        title = DraftCipher.encrypt(draft.title),
        content = DraftCipher.encrypt(draft.content),
    )

    private fun decryptEntity(draft: DraftEntity): DraftEntity = draft.copy(
        title = DraftCipher.decrypt(draft.title),
        content = DraftCipher.decrypt(draft.content),
    )
}
