package ru.example.grocerysales;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DBHelper extends SQLiteOpenHelper {
    public DBHelper(Context context) { super(context, "grocery_store.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE products (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, category TEXT, price REAL NOT NULL, quantity INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE sales (id INTEGER PRIMARY KEY AUTOINCREMENT, product_name TEXT NOT NULL, quantity INTEGER NOT NULL, unit_price REAL NOT NULL, total REAL NOT NULL, date TEXT NOT NULL)");
        db.execSQL("INSERT INTO products(name,category,price,quantity) VALUES('Молоко','Молочные продукты',89.90,25)");
        db.execSQL("INSERT INTO products(name,category,price,quantity) VALUES('Хлеб','Выпечка',45.00,30)");
        db.execSQL("INSERT INTO products(name,category,price,quantity) VALUES('Яблоки','Фрукты',120.00,18)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS products"); db.execSQL("DROP TABLE IF EXISTS sales"); onCreate(db);
    }
    public Cursor getProducts() { return getReadableDatabase().rawQuery("SELECT * FROM products ORDER BY name", null); }
    public boolean addProduct(String name, String category, double price, int quantity) {
        ContentValues v = new ContentValues(); v.put("name", name); v.put("category", category); v.put("price", price); v.put("quantity", quantity);
        return getWritableDatabase().insert("products", null, v) != -1;
    }
    public void deleteProduct(int id) { getWritableDatabase().delete("products", "id=?", new String[]{String.valueOf(id)}); }
    public boolean makeSale(int productId, int count) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT name,price,quantity FROM products WHERE id=?", new String[]{String.valueOf(productId)});
        if (!c.moveToFirst()) { c.close(); return false; }
        String name = c.getString(0); double price = c.getDouble(1); int stock = c.getInt(2); c.close();
        if (count <= 0 || count > stock) return false;
        db.execSQL("UPDATE products SET quantity=quantity-? WHERE id=?", new Object[]{count, productId});
        ContentValues v = new ContentValues(); v.put("product_name", name); v.put("quantity", count); v.put("unit_price", price);
        v.put("total", price * count); v.put("date", new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(new Date()));
        return db.insert("sales", null, v) != -1;
    }
    public Cursor getSales() { return getReadableDatabase().rawQuery("SELECT * FROM sales ORDER BY id DESC", null); }
    public double getRevenue() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(total),0) FROM sales", null);
        double value = c.moveToFirst() ? c.getDouble(0) : 0; c.close(); return value;
    }
    public int getProductCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM products", null);
        int value = c.moveToFirst() ? c.getInt(0) : 0; c.close(); return value;
    }
    public int getSalesCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM sales", null);
        int value = c.moveToFirst() ? c.getInt(0) : 0; c.close(); return value;
    }
}
