package com.example.recordatorios.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [RecordatorioEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recordatorioDao(): RecordatorioDao
}

/** La versión 2 agrega la columna "eliminado" sin perder los recordatorios guardados. */
val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE recordatorios ADD COLUMN eliminado INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * La versión 3 agrega el dueño y el id remoto. Las filas que ya existían quedan sin dueño
 * hasta el primer login (asignarSinDueno) y reciben un id remoto al azar.
 * Quedan pendientes porque nunca se subieron a Firestore.
 */
val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE recordatorios ADD COLUMN usuario_uid TEXT")
        db.execSQL("ALTER TABLE recordatorios ADD COLUMN remoto_id TEXT NOT NULL DEFAULT ''")
        db.execSQL("UPDATE recordatorios SET remoto_id = lower(hex(randomblob(16))), sincronizacion = 'PENDIENTE'")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_recordatorios_remoto_id ON recordatorios (remoto_id)")
    }
}

/** Se llama una sola vez desde Dependencias y la instancia se comparte en toda la app. */
fun crearBase(context: Context): AppDatabase =
    Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "recordatorios.db")
        .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
        .build()
