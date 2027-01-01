package com.hanakokun7.folygonic

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Environment
import java.io.File

data class Word(
    val kotoba: String,
    val imi: String = "",
    val bikou: String = "",
    val kanji: String = "",
    val hinsi: Int = 0,
    val count: Int = 0
)

class DictionaryDb(private val context: Context) {
    private val db: SQLiteDatabase

    init {
        val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "FolygonDic")
        val publicDb = File(publicDir, "Dictionary")
        val legacyDb = context.getDatabasePath("Dictionary")

        if (canUsePublicStorage()) {
            publicDir.mkdirs()
            if (!publicDb.exists() && legacyDb.exists()) {
                legacyDb.copyTo(publicDb, overwrite = false)
            }
        }

        db = if (canUsePublicStorage() && publicDir.canWrite()) {
            SQLiteDatabase.openOrCreateDatabase(publicDb, null)
        } else {
            legacyDb.parentFile?.mkdirs()
            SQLiteDatabase.openOrCreateDatabase(legacyDb, null)
        }
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS dic(
                kotoba TEXT PRIMARY KEY,
                hinsi INTEGER,
                imi TEXT,
                bikou TEXT,
                kanji TEXT,
                count INTEGER DEFAULT 0
            )
        """.trimIndent())
        db.execSQL("CREATE TABLE IF NOT EXISTS flag(lang TEXT, kazu INTEGER)")
    }

    fun canUsePublicStorage(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager()
        }
        return context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun search(query: String): List<Word> = buildMap {
        
        val pattern = "%$query%"
        for (column in listOf("kotoba", "imi", "kanji", "bikou")) {
            db.rawQuery("SELECT kotoba, imi, bikou, kanji, hinsi FROM dic WHERE $column LIKE ? ", arrayOf(pattern)).use { c ->
                val ki = c.getColumnIndexOrThrow("kotoba")
                val ii = c.getColumnIndexOrThrow("imi")
                val bi = c.getColumnIndexOrThrow("bikou")
                val kani = c.getColumnIndexOrThrow("kanji")
                val hi = c.getColumnIndexOrThrow("hinsi")
                while (c.moveToNext()) {
                    val word = Word(c.getString(ki), c.getString(ii), c.getString(bi), c.getString(kani), c.getInt(hi))
                    put(word.kotoba, word)
                }
            }
        }
    }.values.sortedBy { it.kotoba }.toList()

    fun add(word: Word): Boolean {
        return try {
            db.execSQL("INSERT INTO dic(kotoba,kanji,imi,bikou,hinsi,count) VALUES(?,?,?,?,?,0)",
                arrayOf(word.kotoba, word.kanji, word.imi, word.bikou, word.hinsi))
            true
        } catch (_: Exception) { false }
    }

    fun modify(word: Word) {
        db.execSQL("UPDATE dic SET kanji=?, imi=?, bikou=? WHERE kotoba=?",
            arrayOf(word.kanji, word.imi, word.bikou, word.kotoba))
    }

    fun delete(kotoba: String) {
        db.execSQL("DELETE FROM dic WHERE kotoba=?", arrayOf(kotoba))
    }

    fun counts(): List<Int> {
        val out = MutableList(7) { 0 }
        val queries = listOf(
            "SELECT COUNT(*) FROM dic",
            "SELECT COUNT(*) FROM dic WHERE hinsi=0",
            "SELECT COUNT(*) FROM dic WHERE hinsi=1",
            "SELECT COUNT(*) FROM dic WHERE hinsi=2",
            "SELECT COUNT(*) FROM dic WHERE hinsi=3",
            "SELECT COUNT(*) FROM dic WHERE hinsi=4",
            "SELECT COUNT(*) FROM dic WHERE hinsi=5"
        )
        queries.forEachIndexed { i, sql ->
            db.rawQuery(sql, null).use { c -> if (c.moveToFirst()) out[i] = c.getInt(0) }
        }
        return out
    }

    fun studyCounts(): List<Int> {
        val out = mutableListOf(0, 0, 0)
        listOf("SELECT COUNT(*) FROM dic WHERE count=0",
            "SELECT COUNT(*) FROM dic WHERE count=1",
            "SELECT COUNT(*) FROM dic WHERE count>=2").forEachIndexed { i, sql ->
            db.rawQuery(sql, null).use { c -> if (c.moveToFirst()) out[i] = c.getInt(0) }
        }
        return out
    }

    fun setting(): Pair<String, Int>? {
        db.rawQuery("SELECT lang,kazu FROM flag LIMIT 1", null).use { c ->
            return if (c.moveToFirst()) c.getString(0) to c.getInt(1) else null
        }
    }

    fun koutyakugo(): Boolean {
        var lang = setting()?.first
        if ((lang == "ja-JP") || (lang == "ko-KR")){
            return true
        } else {
            return false
        }
    }

    fun kanji_f(): Boolean {
        var lang = setting()?.first
        if ((lang == "ja-JP") || (lang == "zh-CN")){
            return true
        } else {
            return false
        }
    }

    fun setup(lang: String, count: Int) {
        if (setting() == null) db.execSQL("INSERT INTO flag(lang,kazu) VALUES(?,?)", arrayOf(lang, count))
        else db.execSQL("UPDATE flag SET lang=?,kazu=?", arrayOf(lang, count))
    }

    fun studyWords(): List<Word> {
        val setting = setting() ?: return emptyList()
        val total = counts()[0].coerceAtMost(setting.second)
        val newCount = (total * 0.6).toInt()
        val oldCount = total - newCount
        val result = mutableListOf<Word>()
        result += studyQuery(newCount, true)
        val used = result.map { it.kotoba }.toHashSet()
        if (oldCount > 0) {
            result += studyQuery(oldCount, false, used)
        }
        return result
    }

    private fun studyQuery(limit: Int, lowestCount: Boolean, exclude: Set<String> = emptySet(), random: Boolean = false): List<Word> {
        if (limit <= 0) return emptyList()
        val args = mutableListOf<String>()
        val where = if (exclude.isNotEmpty()) {
            val placeholders = exclude.joinToString(",") { "?" }
            args += exclude
            "WHERE kotoba NOT IN ($placeholders)"
        } else ""
        args += limit.toString()
        val order = if (lowestCount) "ORDER BY count ASC, RANDOM()" else "ORDER BY RANDOM()"
        val sql = "SELECT kotoba,imi,bikou,kanji,hinsi,count FROM dic $where $order LIMIT ?"
        val out = mutableListOf<Word>()
        db.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) out += Word(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4), c.getInt(5))
        }
        return out
    }

    fun updateCount(word: Word) {
        db.execSQL("UPDATE dic SET count=? WHERE kotoba=?", arrayOf(word.count, word.kotoba))
    }
}
