package com.bgaudio.recorder

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import java.io.File
import java.io.IOException
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

object BibleOfflineDatabase {
    private const val DATABASE_NAME = "bible_offline.db"
    private val translationIds = listOf("eng_kjv", "ENGWEBP", "eng_bbe", "yor_bib")

    @Synchronized
    fun open(context: Context): SQLiteDatabase {
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        if (databaseFile.exists()) {
            try {
                return openVerified(databaseFile)
            } catch (error: SQLiteException) {
                if (!databaseFile.delete()) {
                    throw IOException("The saved offline Bible is invalid and could not be replaced.", error)
                }
            }
        }

        installBundledDatabase(context, databaseFile)
        return try {
            openVerified(databaseFile)
        } catch (error: SQLiteException) {
            databaseFile.delete()
            throw IOException("The bundled offline Bible database is invalid.", error)
        }
    }

    private fun openVerified(databaseFile: File): SQLiteDatabase {
        val database = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        try {
            validate(database)
            return database
        } catch (error: SQLiteException) {
            database.close()
            throw error
        }
    }

    private fun validate(database: SQLiteDatabase) {
        val translationCount = database.rawQuery(
            "SELECT COUNT(*) FROM translation WHERE id IN (${translationIds.joinToString { "?" }})",
            translationIds.toTypedArray()
        ).use { cursor ->
            if (!cursor.moveToFirst()) 0 else cursor.getInt(0)
        }
        if (translationCount != translationIds.size) {
            throw SQLiteException("The offline Bible is missing one or more translations.")
        }

        translationIds.forEach { translationId ->
            val bookCount = database.rawQuery(
                "SELECT COUNT(*) FROM book WHERE translation_id=?",
                arrayOf(translationId)
            ).use { cursor ->
                if (!cursor.moveToFirst()) 0 else cursor.getInt(0)
            }
            val verseCount = database.rawQuery(
                "SELECT COUNT(*) FROM verse WHERE translation_id=?",
                arrayOf(translationId)
            ).use { cursor ->
                if (!cursor.moveToFirst()) 0 else cursor.getInt(0)
            }
            if (bookCount != 66 || verseCount < 30_000) {
                throw SQLiteException("The offline Bible data for $translationId is incomplete.")
            }
        }
    }

    private fun installBundledDatabase(context: Context, databaseFile: File) {
        val parent = databaseFile.parentFile
            ?: throw IOException("Could not locate the app database directory.")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("Could not create the app database directory.")
        }
        val temporaryFile = File(parent, "$DATABASE_NAME.tmp")
        try {
            val packagedAssets = context.assets.list("")
                ?.toSet()
                ?: throw IOException("Could not list the packaged app assets.")
            val assetName = when {
                DATABASE_NAME in packagedAssets -> DATABASE_NAME
                "$DATABASE_NAME.gz" in packagedAssets -> "$DATABASE_NAME.gz"
                else -> throw IOException(
                    "The bundled offline Bible asset is missing from this app package " +
                        "(expected $DATABASE_NAME or $DATABASE_NAME.gz)."
                )
            }
            context.assets.open(assetName).buffered().use { asset ->
                asset.mark(2)
                val isGzip = asset.read() == GZIP_MAGIC_FIRST && asset.read() == GZIP_MAGIC_SECOND
                asset.reset()
                val databaseInput = if (isGzip) GZIPInputStream(asset) else asset
                databaseInput.use { input ->
                    FileOutputStream(temporaryFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            val verifiedDatabase = try {
                openVerified(temporaryFile)
            } catch (error: SQLiteException) {
                throw IOException("The bundled offline Bible database is invalid or incomplete.", error)
            }
            verifiedDatabase.close()
            if (!temporaryFile.renameTo(databaseFile)) {
                throw IOException("Could not install the offline Bible database.")
            }
        } finally {
            temporaryFile.delete()
        }
    }

    private const val GZIP_MAGIC_FIRST = 0x1f
    private const val GZIP_MAGIC_SECOND = 0x8b
}
