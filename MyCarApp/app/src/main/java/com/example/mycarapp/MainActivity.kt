package com.example.mycarapp

import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var edBrand: EditText
    private lateinit var edModel: EditText
    private lateinit var edYear: EditText
    private lateinit var edPrice: EditText

    private lateinit var btnInsert: Button
    private lateinit var btnUpdate: Button
    private lateinit var btnDelete: Button
    private lateinit var btnQuery: Button

    private lateinit var listView: ListView

    private var items: ArrayList<String> = ArrayList()
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var dbrw: SQLiteDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 初始化元件
        edBrand = findViewById(R.id.edBrand)
        edModel = findViewById(R.id.edModel)
        edYear = findViewById(R.id.edYear)
        edPrice = findViewById(R.id.edPrice)

        btnInsert = findViewById(R.id.btnInsert)
        btnUpdate = findViewById(R.id.btnUpdate)
        btnDelete = findViewById(R.id.btnDelete)
        btnQuery = findViewById(R.id.btnQuery)

        listView = findViewById(R.id.listView)

        // 設定 ListView Adapter
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        listView.adapter = adapter

        // 取得資料庫實例
        dbrw = MyDBHelper(this).writableDatabase

        // 設定按鈕監聽事件
        setListener()

        // 開啟 App 時載入已有資料
        refreshList()
    }

    override fun onDestroy() {
        super.onDestroy()
        dbrw.close()
    }

    private fun setListener() {
        // 新增資料
        btnInsert.setOnClickListener {
            val brand = edBrand.text.toString().trim()
            val model = edModel.text.toString().trim()
            val yearStr = edYear.text.toString().trim()
            val priceStr = edPrice.text.toString().trim()

            if (brand.isEmpty() || model.isEmpty() || yearStr.isEmpty() || priceStr.isEmpty()) {
                showToast("欄位不可為空")
                return@setOnClickListener
            }

            val year = yearStr.toIntOrNull()
            val price = priceStr.toIntOrNull()

            if (year == null || price == null) {
                showToast("年份與價格必須是有效的數字")
                return@setOnClickListener
            }

            // 檢查品牌 (Primary Key) 是否已存在
            val cursor = dbrw.rawQuery("SELECT * FROM carTable WHERE brand = ?", arrayOf(brand))
            if (cursor.count > 0) {
                cursor.close()
                showToast("此品牌已存在，無法新增")
                return@setOnClickListener
            }
            cursor.close()

            try {
                dbrw.execSQL(
                    "INSERT INTO carTable(brand, model, year, price) VALUES(?, ?, ?, ?)",
                    arrayOf<Any>(brand, model, year, price)
                )
                showToast("新增車輛資料成功")
                cleanEditText()
                refreshList()
            } catch (e: Exception) {
                showToast("新增失敗：${e.message}")
            }
        }

        // 修改資料
        btnUpdate.setOnClickListener {
            val brand = edBrand.text.toString().trim()
            val model = edModel.text.toString().trim()
            val yearStr = edYear.text.toString().trim()
            val priceStr = edPrice.text.toString().trim()

            if (brand.isEmpty() || model.isEmpty() || yearStr.isEmpty() || priceStr.isEmpty()) {
                showToast("欄位不可為空")
                return@setOnClickListener
            }

            val year = yearStr.toIntOrNull()
            val price = priceStr.toIntOrNull()

            if (year == null || price == null) {
                showToast("年份與價格必須是有效的數字")
                return@setOnClickListener
            }

            // 檢查品牌是否存在
            val cursor = dbrw.rawQuery("SELECT * FROM carTable WHERE brand = ?", arrayOf(brand))
            if (cursor.count == 0) {
                cursor.close()
                showToast("查無此品牌，無法修改")
                return@setOnClickListener
            }
            cursor.close()

            try {
                dbrw.execSQL(
                    "UPDATE carTable SET model = ?, year = ?, price = ? WHERE brand = ?",
                    arrayOf<Any>(model, year, price, brand)
                )
                showToast("修改成功")
                cleanEditText()
                refreshList()
            } catch (e: Exception) {
                showToast("修改失敗：${e.message}")
            }
        }

        // 刪除資料
        btnDelete.setOnClickListener {
            val brand = edBrand.text.toString().trim()

            if (brand.isEmpty()) {
                showToast("請輸入要刪除的品牌")
                return@setOnClickListener
            }

            // 檢查品牌是否存在
            val cursor = dbrw.rawQuery("SELECT * FROM carTable WHERE brand = ?", arrayOf(brand))
            if (cursor.count == 0) {
                cursor.close()
                showToast("查無此品牌")
                return@setOnClickListener
            }
            cursor.close()

            try {
                dbrw.execSQL("DELETE FROM carTable WHERE brand = ?", arrayOf(brand))
                showToast("刪除成功")
                cleanEditText()
                refreshList()
            } catch (e: Exception) {
                showToast("刪除失敗：${e.message}")
            }
        }

        // 查詢資料
        btnQuery.setOnClickListener {
            val brand = edBrand.text.toString().trim()

            val queryString = if (brand.isEmpty()) {
                "SELECT * FROM carTable"
            } else {
                "SELECT * FROM carTable WHERE brand = ?"
            }

            val selectionArgs = if (brand.isEmpty()) null else arrayOf(brand)

            try {
                val cursor = dbrw.rawQuery(queryString, selectionArgs)
                items.clear()
                if (cursor.count == 0) {
                    showToast("查無資料")
                } else {
                    showToast("共有 ${cursor.count} 筆資料")
                    while (cursor.moveToNext()) {
                        val b = cursor.getString(cursor.getColumnIndexOrThrow("brand"))
                        val m = cursor.getString(cursor.getColumnIndexOrThrow("model"))
                        val y = cursor.getInt(cursor.getColumnIndexOrThrow("year"))
                        val p = cursor.getInt(cursor.getColumnIndexOrThrow("price"))
                        items.add("品牌：$b\n車款：$m\n年份：$y\n價格：$p 元")
                    }
                }
                cursor.close()
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                showToast("查詢失敗：${e.message}")
            }
        }
    }

    private fun refreshList() {
        try {
            val cursor = dbrw.rawQuery("SELECT * FROM carTable", null)
            items.clear()
            while (cursor.moveToNext()) {
                val b = cursor.getString(cursor.getColumnIndexOrThrow("brand"))
                val m = cursor.getString(cursor.getColumnIndexOrThrow("model"))
                val y = cursor.getInt(cursor.getColumnIndexOrThrow("year"))
                val p = cursor.getInt(cursor.getColumnIndexOrThrow("price"))
                items.add("品牌：$b\n車款：$m\n年份：$y\n價格：$p 元")
            }
            cursor.close()
            adapter.notifyDataSetChanged()
        } catch (e: Exception) {
            showToast("載入列表失敗：${e.message}")
        }
    }

    private fun cleanEditText() {
        edBrand.setText("")
        edModel.setText("")
        edYear.setText("")
        edPrice.setText("")
    }

    private fun showToast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}
