package com.tastyhomemadina.ordermanager

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("madina_orders", MODE_PRIVATE) }
    private val orders = mutableListOf<JSONObject>()
    private val menu = mutableListOf("Rice & Curry", "Fried Rice", "Kottu", "Biriyani", "Fish Rice")
    private lateinit var root: LinearLayout
    private var language = "en"
    private fun tr(en: String, si: String, ta: String) = when(language) { "si" -> si; "ta" -> ta; else -> en }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); load(); showHome() }
    private fun load() {
        try { val a=JSONArray(prefs.getString("orders","[]")); for(i in 0 until a.length()) orders.add(a.getJSONObject(i)) } catch (_:Exception) {}
        try { val a=JSONArray(prefs.getString("menu","[]")); if(a.length()>0){menu.clear(); for(i in 0 until a.length()) menu.add(a.getString(i))} } catch (_:Exception) {}
    }
    private fun save() {
        val a=JSONArray(); orders.forEach{a.put(it)}; prefs.edit().putString("orders",a.toString()).putString("menu",JSONArray(menu).toString()).apply()
    }
    private fun text(s:String, size:Float=16f, bold:Boolean=false): TextView = TextView(this).apply {
        text=s; textSize=size; setTextColor(0xff202020.toInt()); if(bold) setTypeface(null,Typeface.BOLD); setPadding(12,10,12,10)
    }
    private fun button(s:String, action:()->Unit) = Button(this).apply { text=s; setOnClickListener{action()} }
    private fun base(title:String) {
        root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(16,16,16,16); setBackgroundColor(0xfffffbf3.toInt()) }
        val scroll=ScrollView(this); scroll.addView(root); setContentView(scroll)
        root.addView(text("Tasty Home Madina Kitchen",22f,true))
        root.addView(text(title,18f,true))
    }
    private fun showHome() {
        base(tr("Order Manager","ඇණවුම් කළමනාකරු","ஆர்டர் மேலாளர்"))
        val lang=Spinner(this); lang.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("English","සිංහල","தமிழ்"))
        lang.setSelection(listOf("en","si","ta").indexOf(language)); lang.onItemSelectedListener=object: android.widget.AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(p:android.widget.AdapterView<*>?) {}
            override fun onItemSelected(p:android.widget.AdapterView<*>?,v:View?,pos:Int,id:Long){ language=listOf("en","si","ta")[pos] }
        }; root.addView(lang)
        root.addView(button(tr("Add new order","අලුත් ඇණවුමක්","புதிய ஆர்டர்")){ addOrder() })
        root.addView(button(tr("Today's orders","අද ඇණවුම්","இன்றைய ஆர்டர்கள்")){ showOrders() })
        root.addView(button(tr("Manage menu items","කෑම වර්ග කළමනාකරණය","உணவு பட்டியல்")){ manageMenu() })
        root.addView(button(tr("Daily summary","දෛনিক වාර්තාව","தினசரி அறிக்கை")){ summary() })
        root.addView(text("Saved orders: ${orders.size}",14f))
    }
    private fun addOrder() {
        base(tr("New order","අලුත් ඇණවුම","புதிய ஆர்டர்"))
        val customer=EditText(this).apply{hint=tr("Customer name","පාරිභෝගික නම","வாடிக்கையாளர் பெயர்")}
        val phone=EditText(this).apply{hint=tr("Phone (optional)","දුරකථන අංකය (අත්‍යවශ්‍ය නැත)","தொலைபேசி (விருப்பம்)")}
        root.addView(customer); root.addView(phone)
        val checks=mutableListOf<CheckBox>()
        menu.forEach { item -> val c=CheckBox(this).apply{text=item}; checks.add(c); root.addView(c) }
        val subtotal=EditText(this).apply{hint=tr("Subtotal in LKR","එකතුව රුපියල්","மொத்தம் LKR"); inputType=2}
        val discount=EditText(this).apply{hint=tr("Discount amount or %","වට්ටම මුදල හෝ %","தள்ளுபடி தொகை அல்லது %"); inputType=8194}
        val type=Spinner(this).apply{adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Fixed LKR","Percentage %"))}
        root.addView(subtotal); root.addView(type); root.addView(discount)
        root.addView(button(tr("Save order","ඇණවුම සුරකින්න","ஆர்டரை சேமிக்கவும்")) {
            val sub=subtotal.text.toString().toDoubleOrNull() ?: 0.0
            val raw=discount.text.toString().toDoubleOrNull() ?: 0.0
            val off=(if(type.selectedItemPosition==1) sub*raw/100.0 else raw).coerceIn(0.0,sub)
            val selected=checks.filter{it.isChecked}.joinToString(", "){it.text.toString()}
            val o=JSONObject().put("customer",customer.text.toString()).put("phone",phone.text.toString())
                .put("items",selected).put("subtotal",sub).put("discount",off).put("total",sub-off)
                .put("status","Pending").put("date",SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date()))
            orders.add(o); save(); showOrders()
        })
        root.addView(button(tr("Back","ආපසු","பின்")){showHome()})
    }
    private fun showOrders() {
        base(tr("Orders","ඇණවුම්","ஆர்டர்கள்"))
        if(orders.isEmpty()) root.addView(text(tr("No orders yet","තවම ඇණවුම් නැත","ஆர்டர்கள் இல்லை")))
        orders.forEachIndexed { i,o ->
            root.addView(text("${o.optString("customer")} • ${o.optString("items")}\n${o.optString("status")} | Total: LKR ${"%.2f".format(o.optDouble("total"))}",15f,true))
            root.addView(button("Mark completed / සම්පූර්ණයි / முடிந்தது"){o.put("status","Completed");save();showOrders()})
        }
        root.addView(button(tr("Back","ආපසු","பின்")){showHome()})
    }
    private fun manageMenu() {
        base(tr("Menu items","කෑම වර්ග","உணவு வகைகள்"))
        menu.forEach{root.addView(text("• $it"))}
        val item=EditText(this).apply{hint=tr("New food item","අලුත් කෑම වර්ගය","புதிய உணவு")}
        root.addView(item); root.addView(button(tr("Add item","එකතු කරන්න","சேர்க்கவும்")){if(item.text.isNotBlank()){menu.add(item.text.toString());save();manageMenu()}})
        root.addView(button(tr("Back","ආපසු","பின்")){showHome()})
    }
    private fun summary() {
        base(tr("Daily summary","දෛනික වාර්තාව","தினசரி அறிக்கை"))
        val today=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())
        val todays=orders.filter{it.optString("date")==today}
        val sales=todays.sumOf{it.optDouble("total")}
        root.addView(text("Orders: ${todays.size}\nSales: LKR ${"%.2f".format(sales)}\nCompleted: ${todays.count{it.optString("status")=="Completed"}}",18f,true))
        root.addView(button(tr("Back","ආපසු","பின்")){showHome()})
    }
}
