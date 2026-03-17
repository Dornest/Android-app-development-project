package com.sunsafe.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sunsafe.app.data.local.dao.ExposureSessionDao
import com.sunsafe.app.data.local.dao.UvCacheDao
import com.sunsafe.app.data.local.entities.Converters
import com.sunsafe.app.data.local.entities.ExposureSessionEntity
import com.sunsafe.app.data.local.entities.UvCacheEntity

/**
 * Room Database definition for SunSafe.
 *
 * - version: Increment this when changing the schema; write a Migration if needed.
 * - exportSchema: true in prod to keep schema history under version control.
 * - TypeConverters: Register any type converter classes here.
 *
 * Accessed via Hilt injection; never instantiate directly.
 */
@Database(
    entities = [
        ExposureSessionEntity::class,
        UvCacheEntity::class
    ],
    version = 1,
    exportSchema = false   // set to true + configure schemaLocation for production
)
@TypeConverters(Converters::class)
abstract class SunSafeDatabase : RoomDatabase() {
    abstract fun exposureSessionDao(): ExposureSessionDao
    abstract fun uvCacheDao(): UvCacheDao

    companion object {
        const val DATABASE_NAME = "sunsafe_database"
    }
}
