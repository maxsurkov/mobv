package sk.mpage.myapplication

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val userId: Long = 0,
    @ColumnInfo(name = "first_name") val firstName: String,
    val lastName: String = ""
){
    // Toto pole Room úplne odignoruje a nebude ho hľadať v konštruktore
    @Ignore
    var isSelected: Boolean = false
}


@Dao
interface UserDao {
    // Zoradenie používateľov abecedne podľa mena
    @Query("SELECT * FROM users ORDER BY first_name ASC")
    fun getAllUsers(): Flow<List<User>>

    // Filtrovanie používateľov podľa ID
    @Query("SELECT * FROM users WHERE userId = :id")
    fun getUserById(id: Long): Flow<User>

    // Získanie len prvých 10 záznamov
    @Query("SELECT * FROM users LIMIT 10")
    fun getRecentUsers(): Flow<List<User>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Update
    suspend fun updateUser(user: User)

    @Delete
    suspend fun deleteUser(user: User)
}

@Database(entities = [User::class], version = 1)
abstract class MyDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: MyDatabase? = null

        fun getDatabase(context: Context): MyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MyDatabase::class.java,
                    "my_database.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


class UserLocalDataSource(private val userDao: UserDao) {
    // Zapuzdrenie DAO volaní
    fun getAllUsers() = userDao.getAllUsers()

    suspend fun saveUser(user: User) {
        userDao.insertUser(user)
    }
}

class UserRepository(private val localData: UserLocalDataSource) {
    // Repozitár len deleguje požiadavku na LocalDataSource
    val users: Flow<List<User>> = localData.getAllUsers()

    suspend fun addUser(name: String) {
        val newUser = User(firstName = name)
        localData.saveUser(newUser)
    }
}


class UserViewModel(private val repository: UserRepository) : ViewModel() {
    var nameInput by mutableStateOf("")

    val users = repository.users.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSaveClick() {
        viewModelScope.launch {
            repository.addUser(nameInput)
            nameInput = ""
        }
    }
}