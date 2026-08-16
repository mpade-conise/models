package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.ChatMessage
import com.example.data.model.CommandType
import com.example.data.model.InteractionType
import com.example.data.model.MemoryEntity
import com.example.data.model.MessageSender
import com.example.data.model.UserInteractionLogEntity

class Converters {
    @TypeConverter
    fun fromSender(sender: MessageSender): String = sender.name

    @TypeConverter
    fun toSender(value: String): MessageSender = try {
        MessageSender.valueOf(value)
    } catch (e: Exception) {
        MessageSender.SYSTEM
    }

    @TypeConverter
    fun fromCommandType(type: CommandType): String = type.name

    @TypeConverter
    fun toCommandType(value: String): CommandType = try {
        CommandType.valueOf(value)
    } catch (e: Exception) {
        CommandType.NONE
    }

    @TypeConverter
    fun fromInteractionType(type: InteractionType): String = type.name

    @TypeConverter
    fun toInteractionType(value: String): InteractionType = try {
        InteractionType.valueOf(value)
    } catch (e: Exception) {
        InteractionType.ERROR_EVENT
    }
}

@Database(
    entities = [ChatMessage::class, MemoryEntity::class, UserInteractionLogEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun memoryDao(): MemoryDao
    abstract fun interactionLogDao(): InteractionLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "koni_assistant_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
