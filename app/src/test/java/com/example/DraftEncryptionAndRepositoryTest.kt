package com.example

import com.example.data.local.DraftDao
import com.example.data.local.DraftEntity
import com.example.data.repository.DraftRepository
import com.example.security.EncryptionException
import com.example.security.TextCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeDraftDao : DraftDao {
    private val rowsFlow = MutableStateFlow<List<DraftEntity>>(emptyList())
    private var nextId = 1L

    fun rawRows(): List<DraftEntity> = rowsFlow.value

    override fun observeAllDrafts(): Flow<List<DraftEntity>> = rowsFlow

    override suspend fun getActiveDraft(): DraftEntity? =
        rowsFlow.value.filter { it.isActive }.maxByOrNull { it.updatedAt }

    override suspend fun getDraftById(id: Long): DraftEntity? =
        rowsFlow.value.firstOrNull { it.id == id }

    override suspend fun clearActiveFlags() {
        rowsFlow.value = rowsFlow.value.map { it.copy(isActive = false) }
    }

    override suspend fun setActiveDraft(id: Long) {
        rowsFlow.value = rowsFlow.value.map { it.copy(isActive = it.id == id) }
    }

    override suspend fun insertDraft(draft: DraftEntity): Long {
        val assignedId = if (draft.id == 0L) nextId++ else draft.id
        val entity = draft.copy(id = assignedId)
        val filtered = rowsFlow.value.filterNot { it.id == assignedId }
        rowsFlow.value = (filtered + entity).sortedWith(
            compareByDescending<DraftEntity> { it.isPinned }.thenByDescending { it.updatedAt }
        )
        return assignedId
    }

    override suspend fun updateDraft(draft: DraftEntity) {
        rowsFlow.value = rowsFlow.value.map { if (it.id == draft.id) draft else it }
    }

    override suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long) {
        rowsFlow.value = rowsFlow.value.map {
            if (it.id == id) it.copy(isPinned = pinned, updatedAt = updatedAt) else it
        }
    }

    override suspend fun deleteDraftById(id: Long) {
        rowsFlow.value = rowsFlow.value.filterNot { it.id == id }
    }

    override suspend fun deleteUnpinnedInactiveDrafts() {
        rowsFlow.value = rowsFlow.value.filter { it.isPinned || it.isActive }
    }

    override suspend fun deleteExpiredUnpinnedDrafts(cutoffMillis: Long) {
        rowsFlow.value = rowsFlow.value.filter { it.isPinned || it.updatedAt >= cutoffMillis }
    }
}

class FakePrefixCipher(private var shouldFail: Boolean = false) : TextCipher {
    fun setFail(fail: Boolean) {
        shouldFail = fail
    }

    override fun encrypt(plainText: String): Result<String> {
        if (shouldFail) return Result.failure(EncryptionException("Simulated keystore failure"))
        if (plainText.isEmpty()) return Result.success("")
        return Result.success("enc:v1:FAKEIV:$plainText")
    }

    override fun decrypt(storedValue: String): Result<String> {
        if (!storedValue.startsWith("enc:v1:")) return Result.success(storedValue)
        if (shouldFail) return Result.failure(EncryptionException("Simulated decrypt failure"))
        val payload = storedValue.removePrefix("enc:v1:")
        val sep = payload.indexOf(':')
        if (sep <= 0) return Result.failure(EncryptionException("Corrupt payload"))
        return Result.success(payload.substring(sep + 1))
    }
}

class DraftEncryptionAndRepositoryTest {

    @Test
    fun `when encryption fails plaintext is never saved and error is surfaced`() = runTest {
        val dao = FakeDraftDao()
        val cipher = FakePrefixCipher(shouldFail = true)
        val repository = DraftRepository(dao, cipher)

        val secret = "متن محرمانه نباید خام ذخیره شود"
        assertNull(repository.saveActiveDraft(null, secret))
        assertNull(repository.saveExternalCapturedDraft(null, secret, "com.app", "App"))
        assertNull(repository.saveSnapshot(secret))
        assertNull(
            repository.restoreDraft(
                DraftEntity(
                    title = "t",
                    content = secret,
                    charCount = secret.length,
                    wordCount = 6,
                    createdAt = 1L,
                    updatedAt = 1L,
                )
            )
        )

        assertTrue("Database must remain empty on encryption error", dao.rawRows().isEmpty())
        assertNotNull("Encryption error must be exposed", repository.encryptionError.value)

        repository.clearEncryptionError()
        assertNull(repository.encryptionError.value)
    }

    @Test
    fun `when encryption succeeds raw rows store ciphertext and repository decrypts transparently`() = runTest {
        val dao = FakeDraftDao()
        val cipher = FakePrefixCipher(shouldFail = false)
        val repository = DraftRepository(dao, cipher)

        val savedId = repository.saveExternalCapturedDraft(
            currentDraftId = null,
            content = "سلام دنیا",
            sourcePackage = "com.example.chat",
            sourceAppLabel = "Chat",
        )
        assertNotNull(savedId)
        val raw = dao.rawRows().single()
        assertTrue(raw.content.startsWith("enc:v1:"))
        assertTrue(raw.title.startsWith("enc:v1:"))

        val decrypted = repository.allDrafts.first().single()
        assertEquals("سلام دنیا", decrypted.content)
        assertEquals("سلام دنیا", decrypted.title)
        assertNull(repository.encryptionError.value)
    }

    @Test
    fun `corrupt ciphertext triggers error and returns empty safe content`() = runTest {
        val dao = FakeDraftDao()
        val cipher = FakePrefixCipher(shouldFail = false)
        val repository = DraftRepository(dao, cipher)

        dao.insertDraft(
            DraftEntity(
                title = "enc:v1:corrupt_no_colon",
                content = "enc:v1:corrupt_no_colon",
                charCount = 10,
                wordCount = 2,
                createdAt = 1L,
                updatedAt = 1L,
            )
        )

        val decrypted = repository.allDrafts.first().single()
        assertEquals("", decrypted.content)
        assertEquals("—", decrypted.title)
        assertNotNull(repository.encryptionError.value)
    }
}
