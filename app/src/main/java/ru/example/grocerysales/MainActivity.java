package ru.example.grocerysales;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.database.Cursor;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.ContentValues;
import android.graphics.Color;
import android.text.InputType;
import java.util.Locale;

public class MainActivity extends Activity {
    private DBHelper db;
    private LinearLayout content;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = new DBHelper(this);
        content = findViewById(R.id.content);
        findViewById(R.id.btnHome).setOnClickListener(v -> showHome());
        findViewById(R.id.btnProducts).setOnClickListener(v -> showProducts());
        findViewById(R.id.btnSales).setOnClickListener(v -> showSales());
        showHome();
    }

    private void prepare(String title) {
        content.removeAllViews();
        TextView heading = new TextView(this);
        heading.setText(title); heading.setTextSize(22); heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(Color.rgb(35,75,40)); heading.setPadding(4,8,4,16);
        content.addView(heading);
    }
    private TextView text(String value, int size) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(Color.rgb(45,45,45)); t.setPadding(12,10,12,10); return t;
    }
    private Button button(String value) {
        Button b = new Button(this); b.setText(value); return b;
    }
    private void showHome() {
        prepare("Главная панель");
        content.addView(text("Товарных позиций: " + db.getProductCount(), 18));
        content.addView(text("Количество продаж: " + db.getSalesCount(), 18));
        content.addView(text(String.format(Locale.getDefault(), "Общая выручка: %.2f ₽", db.getRevenue()), 20));
        content.addView(text("Быстрые действия", 18));
        Button p = button("Перейти к товарам"); p.setOnClickListener(v -> showProducts()); content.addView(p);
        Button s = button("Посмотреть продажи"); s.setOnClickListener(v -> showSales()); content.addView(s);
        content.addView(text("При первом запуске добавлены тестовые товары: молоко, хлеб и яблоки. Их можно удалить и заменить своими.", 14));
    }
    private void showProducts() {
        prepare("Список товаров");
        Button add = button("+ Добавить товар"); add.setOnClickListener(v -> addProductDialog()); content.addView(add);
        Cursor c = db.getProducts();
        if (c.getCount() == 0) content.addView(text("Товаров пока нет. Добавьте первый товар.", 16));
        while (c.moveToNext()) {
            int id = c.getInt(0); String name = c.getString(1); String category = c.getString(2);
            double price = c.getDouble(3); int qty = c.getInt(4);
            LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(8,8,8,8); card.setBackgroundColor(Color.WHITE);
            TextView info = text(name + " (" + category + ")\nЦена: " + String.format(Locale.getDefault(),"%.2f ₽",price) + "   Остаток: " + qty, 16);
            info.setTypeface(null, Typeface.BOLD); card.addView(info);
            LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
            Button sell = button("Продать"); sell.setOnClickListener(v -> saleDialog(id, name, qty));
            Button del = button("Удалить"); del.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Удалить товар?").setMessage(name).setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,w)->{db.deleteProduct(id);showProducts();}).show());
            actions.addView(sell, new LinearLayout.LayoutParams(0,-2,1)); actions.addView(del, new LinearLayout.LayoutParams(0,-2,1));
            card.addView(actions);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,0,0,10); content.addView(card,lp);
        }
        c.close();
    }
    private EditText field(String hint, int type) {
        EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); return e;
    }
    private void addProductDialog() {
        LinearLayout form = new LinearLayout(this); form.setPadding(20,5,20,5); form.setOrientation(LinearLayout.VERTICAL);
        EditText name = field("Название товара", InputType.TYPE_CLASS_TEXT);
        EditText category = field("Категория", InputType.TYPE_CLASS_TEXT);
        EditText price = field("Цена, например 99.90", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText qty = field("Количество на складе", InputType.TYPE_CLASS_NUMBER);
        form.addView(name); form.addView(category); form.addView(price); form.addView(qty);
        new AlertDialog.Builder(this).setTitle("Новый товар").setView(form)
            .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{
                try {
                    String n=name.getText().toString().trim(), cat=category.getText().toString().trim();
                    double pr=Double.parseDouble(price.getText().toString().replace(',','.'));
                    int q=Integer.parseInt(qty.getText().toString());
                    if(n.isEmpty() || pr<0 || q<0) throw new Exception();
                    db.addProduct(n,cat.isEmpty()?"Без категории":cat,pr,q); showProducts();
                } catch(Exception ex) { Toast.makeText(this,"Проверьте название, цену и количество",Toast.LENGTH_LONG).show(); }
            }).show();
    }
    private void saleDialog(int id, String name, int stock) {
        if(stock<=0) { Toast.makeText(this,"Товар закончился",Toast.LENGTH_SHORT).show(); return; }
        EditText count = field("Количество (доступно: "+stock+")",InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this).setTitle("Продажа: "+name).setView(count)
            .setNegativeButton("Отмена",null).setPositiveButton("Оформить",(d,w)->{
                try { int n=Integer.parseInt(count.getText().toString()); if(!db.makeSale(id,n)) throw new Exception();
                    Toast.makeText(this,"Продажа оформлена",Toast.LENGTH_SHORT).show(); showProducts();
                } catch(Exception ex) { Toast.makeText(this,"Укажите корректное количество, не больше остатка",Toast.LENGTH_LONG).show(); }
            }).show();
    }
    private void showSales() {
        prepare("История продаж");
        content.addView(text(String.format(Locale.getDefault(),"Общая выручка: %.2f ₽",db.getRevenue()),20));
        Cursor c=db.getSales();
        if(c.getCount()==0) content.addView(text("Продаж пока нет.",16));
        while(c.moveToNext()) {
            String name=c.getString(1); int qty=c.getInt(2); double unit=c.getDouble(3), total=c.getDouble(4); String date=c.getString(5);
            content.addView(text(date+"\n"+name+" — "+qty+" шт. × "+String.format(Locale.getDefault(),"%.2f ₽",unit)+" = "+String.format(Locale.getDefault(),"%.2f ₽",total),16));
            View line=new View(this); line.setBackgroundColor(Color.LTGRAY); content.addView(line,new LinearLayout.LayoutParams(-1,1));
        }
        c.close();
    }
    @Override protected void onDestroy() { db.close(); super.onDestroy(); }
}
