package com.bgaudio.recorder

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

object BibleOfflineDatabase {
    private const val DATABASE_NAME = "bible_offline.db"

    @Synchronized
    fun open(context: Context): SQLiteDatabase {
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        if (!databaseFile.exists()) {
            databaseFile.parentFile?.mkdirs()
            val temporaryFile = File(databaseFile.parentFile, "$DATABASE_NAME.tmp")
            try {
                context.assets.open("bible_offline.db.gz").use { asset ->
                    GZIPInputStream(asset).use { compressed ->
                        FileOutputStream(temporaryFile).use { output ->
                            compressed.copyTo(output)
                        }
                    }
                }
                if (!temporaryFile.renameTo(databaseFile)) {
                    throw IllegalStateException("Could not install the offline Bible database.")
                }
            } finally {
                temporaryFile.delete()
            }
        }
        return SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
    }
}
