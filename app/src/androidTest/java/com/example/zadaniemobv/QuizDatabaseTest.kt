package com.example.zadaniemobv

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.zadaniemobv.data.*
import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class QuizDatabaseTest {
    private lateinit var database: QuizDatabase
    private lateinit var dao: QuizDao
    @Before fun setup() {
        database = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,
            QuizDatabase::class.java).build()
        dao = database.quizDao()
    }
    @After fun close() { database.close() }
    private fun game(id: String, correct: Int = 1, total: Int = 2) = GameEntity(id, 1000, 2000, LocalDate.of(2026, 11, 5),
        "General", Difficulty.ANY, QuestionType.BOOLEAN, GameMode.MARATHON, 1000, total, correct, total - correct)
    private fun answers(id: String) = listOf(
        AnswerEntity(id, 1, "\"Otazka\" & é", "General", "easy", listOf("Áno, \"áno\"", "Nie\nnie"), 0, 0, 500),
        AnswerEntity(id, 2, "Otazka 2", "General", "easy", listOf("Ano", "Nie"), 0, null, 15_000))

    @Test fun savesCompleteRelationAndConvertersAndRetryDoesNotDuplicate() = runBlocking {
        val stored = dao.save(game("one"), answers("one"))
        val second = dao.save(game("one"), answers("one"))
        assertEquals(stored, second)
        assertTrue(stored.personalBest)
        val detail = dao.detail("one")!!
        assertEquals(answers("one"), detail.answers.sortedBy { it.position })
        assertEquals(LocalDate.of(2026, 11, 5), detail.game.completedDate)
        assertEquals(1, dao.allGames().size)
    }
    @Test fun failedChildInsertRollsBackParentAndAllChildren() = runBlocking {
        val duplicate = answers("bad").first()
        try {
            dao.save(game("bad"), listOf(duplicate, duplicate))
            fail("Ocakavana chyba unikatneho kluca")
        } catch (_: android.database.sqlite.SQLiteConstraintException) { }
        assertNull(dao.detail("bad"))
        assertEquals(0, dao.allGames().size)
        dao.save(game("good"), answers("good"))
        assertTrue(dao.game("good")!!.personalBest)
    }
    @Test fun equalMarathonScoreDoesNotSetNewRecord() = runBlocking {
        dao.save(game("first"), answers("first"))
        val tied = dao.save(game("tied"), answers("tied"))
        assertFalse(tied.personalBest)
        assertEquals(1, dao.marathonBest())
    }
    @Test fun htmlEntitiesAreDecoded() {
        assertEquals("\"Tom\" & Jerry's café", decodeHtml("&quot;Tom&quot; &amp; Jerry&#039;s caf&eacute;"))
    }
}
