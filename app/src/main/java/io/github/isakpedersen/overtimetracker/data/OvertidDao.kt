package io.github.isakpedersen.overtimetracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface OvertidDao {
    @Query("SELECT * FROM active_timer LIMIT 1")
    fun observeActiveTimer(): Flow<ActiveTimer?>

    /** Sessions that started in the half-open range [from, to). */
    @Query("SELECT * FROM sessions WHERE start >= :from AND start < :to ORDER BY start")
    fun observeSessionsStartedBetween(from: Instant, to: Instant): Flow<List<Session>>

    @Query("SELECT * FROM sessions ORDER BY start")
    suspend fun allSessions(): List<Session>

    @Query("SELECT * FROM sessions ORDER BY start")
    fun observeAllSessions(): Flow<List<Session>>

    @Query("SELECT * FROM withdrawals ORDER BY date, id")
    suspend fun allWithdrawals(): List<Withdrawal>

    /** Newest first, as they are listed on screen. */
    @Query("SELECT * FROM withdrawals ORDER BY date DESC, id DESC")
    fun observeWithdrawals(): Flow<List<Withdrawal>>

    /** Does nothing if a timer is already running, so a double tap keeps the first start time. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun startTimer(timer: ActiveTimer)

    /** Saves the session and clears the timer together, so a crash can't lose or duplicate it. */
    @Transaction
    suspend fun stopTimer(end: Instant) {
        val timer = activeTimer() ?: return
        insertSession(Session(start = timer.start, end = maxOf(end, timer.start)))
        clearActiveTimer()
    }

    @Query("SELECT * FROM active_timer LIMIT 1")
    suspend fun activeTimer(): ActiveTimer?

    @Insert
    suspend fun insertSession(session: Session)

    @Insert
    suspend fun insertSessions(sessions: List<Session>)

    /** Adds the entries that aren't already saved, and returns how many that was. */
    @Transaction
    suspend fun importEntries(entries: CsvEntries): Int {
        val sessions = newSessions(entries.sessions, allSessions())
        val withdrawals = newWithdrawals(entries.withdrawals, allWithdrawals())
        insertSessions(sessions)
        insertWithdrawals(withdrawals)
        return sessions.size + withdrawals.size
    }

    @Query("DELETE FROM active_timer")
    suspend fun clearActiveTimer()

    @Update
    suspend fun updateSession(session: Session)

    @Delete
    suspend fun deleteSession(session: Session)

    @Insert
    suspend fun insertWithdrawal(withdrawal: Withdrawal)

    @Insert
    suspend fun insertWithdrawals(withdrawals: List<Withdrawal>)

    @Update
    suspend fun updateWithdrawal(withdrawal: Withdrawal)

    @Delete
    suspend fun deleteWithdrawal(withdrawal: Withdrawal)
}
