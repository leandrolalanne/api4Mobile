package com.example.recordatorios.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [RecordatorioEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recordatorioDao(): RecordatorioDao
}

/** La versión 2 agrega la columna "eliminado" sin perder los recordatorios guardados. */
val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE recordatorios ADD COLUMN eliminado INTEGER NOT NULL DEFAULT 0")
    }
}

/** Se llama una sola vez desde Dependencias y la instancia se comparte en toda la app. */
fun crearBase(context: Context): AppDatabase =
    Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "recordatorios.db")
        .addMigrations(MIGRACION_1_2)
        .build()
