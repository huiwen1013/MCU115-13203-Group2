package com.example.mycarapp

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MyDBHelper(
    context: Context,
    name: String = DB_NAME,
    factory: SQLiteDatabase.CursorFactory? = null,
    version: Int = DB_VERSION
) : SQLiteOpenHelper(context, name, factory, version) {

    companion object {
        private const val DB_NAME = "carDatabase"
        private const val DB_VERSION = 1
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTableSql = "CREATE TABLE carTable(brand TEXT PRIMARY KEY NOT NULL, model TEXT NOT NULL, year INTEGER NOT NULL, price INTEGER NOT NULL)"
        db.execSQL(createTableSql)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS carTable")
        onCreate(db)
    }
}
