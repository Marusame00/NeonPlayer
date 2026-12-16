package com.neonplayer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        QueueItemEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class NeonDatabase : RoomDatabase() {

    abstract fun trackDao(): TrackDao

    abstract fun playlistDao(): PlaylistDao

    abstract fun queueDao(): QueueDao

    companion object {
        const val NAME = "neon.db"

        fun build(context: Context): NeonDatabase = Room.databaseBuilder(
            context.applicationContext,
            NeonDatabase::class.java,
            NAME,
        ).addMigrations(MIGRATION_1_2).build()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN edited INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
