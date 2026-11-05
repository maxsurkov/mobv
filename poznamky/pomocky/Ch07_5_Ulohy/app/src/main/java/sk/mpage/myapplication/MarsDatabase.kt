package sk.mpage.myapplication

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "mars_properties")
data class MarsPropertyEntity(
    @PrimaryKey val id: String,
    val price: Long,
    val type: String,
    val imgSrc: String
)

@Dao
interface MarsDao {
    @Query("SELECT * FROM mars_properties")
    fun getProperties(): Flow<List<MarsPropertyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(properties: List<MarsPropertyEntity>)
}

@Database(entities = [MarsPropertyEntity::class], version = 1, exportSchema = false)
abstract class MarsDatabase : RoomDatabase() {
    abstract val marsDao: MarsDao

    companion object {
        @Volatile
        private var INSTANCE: MarsDatabase? = null

        fun getDatabase(context: Context): MarsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MarsDatabase::class.java,
                    "mars_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
