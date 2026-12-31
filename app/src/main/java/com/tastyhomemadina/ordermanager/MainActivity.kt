package com.tastyhomemadina.ordermanager

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Typeface
import android.text.InputType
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
    private val menu = mutableListOf<JSONObject>()
    private lateinit var root: LinearLayout
    private var language = "en"
    private fun tr(en: String, si: String, ta: String) = when (language) { "si" -> si; "ta" -> ta; else -> en }

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); load(); showHome() }

    private fun load() {
        try { val a = JSONArray(prefs.getString("orders", "[]")); for (i in 0 until a.length()) orders.add(a.getJSONObject(i)) } catch (_: Exception) {}
        try {
            val a = JSONArray(prefs.getString("menu", "[]"))
            for (i in 0 until a.length()) {
                val v = a.get(i)
                if (v is JSONObject) menu.add(v)
                else if (v is String) menu.add(JSONObject().put("name", v).put("price", 0.0))
            }
        } catch (_: Exception) {}
        if (menu.isEmpty()) {
            listOf("Rice & Curry", "Fried Rice", "Kottu", "Biriyani", "Fish Rice").forEach { menu.add(JSONObject().put("name", it).put("price", 0.0)) }
        }
    }

    private fun save() {
        val a = JSONArray(); orders.forEach { a.put(it) }
        val m = JSONArray(); menu.forEach { m.put(it) }
        prefs.edit().putString("orders", a.toString()).putString("menu", m.toString()).apply()
    }

    private fun text(s: String, size: Float = 16f, bold: Boolean = false): TextView = TextView(this).apply {
        text = s; textSize = size; setTextColor(0xff202020.toInt()); if (bold) setTypeface(null, Typeface.BOLD); setPadding(12, 10, 12, 10)
    }
    private fun button(s: String, action: () -> Unit) = Button(this).apply { text = s; setOnClickListener { action() } }
    private fun field(hintText: String, number: Boolean = false) = EditText(this).apply {
        hint = hintText; textSize = 16f; if (number) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    }
    private fun base(title: String) {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 16, 16, 16); setBackgroundColor(0xfffffbf3.toInt()) }
        val scroll = ScrollView(this); scroll.addView(root); setContentView(scroll)
        root.addView(text("Tasty Home Madina Kitchen", 22f, true)); root.addView(text(title, 18f, true))
    }

    private fun showHome() {
        base(tr("Order Manager", "ඇණවුම් කළමනාකරු", "ஆர்டர் மேலாளர்"))
        val lang = Spinner(this)
        lang.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("English", "සිංහල", "தமிழ்"))
        lang.setSelection(listOf("en", "si", "ta").indexOf(language))
        lang.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p: AdapterView<*>?) {}
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { val next = listOf("en", "si", "ta")[pos]; if (next != language) { language = next; showHome() } }
        }
        root.addView(lang)
        root.addView(button(tr("+ New order", "+ අලුත් ඇණවුමක්", "+ புதிய ஆர்டர்")) { addOrder() })
        root.addView(button(tr("Today's orders", "අද ඇණවුම්", "இன்றைய ஆர்டர்கள்")) { showOrders() })
        root.addView(button(tr("Manage menu and prices", "කෑම වර්ග සහ මිල කළමනාකරණය", "உணவு மற்றும் விலைகள்")) { manageMenu() })
        root.addView(button(tr("Daily sales summary", "දෛනික විකුණුම් වාර්තාව", "தினசரி விற்பனை அறிக்கை")) { summary() })
        root.addView(text("${tr("Saved orders", "සුරැකි ඇණවුම්", "சேமித்த ஆர்டர்கள்")}: ${orders.size}", 14f))
    }

    private fun addOrder() {
        base(tr("New order", "අලුත් ඇණවුම", "புதிய ஆர்டர்"))
        val customer = field(tr("Customer name", "පාරිභෝගික නම", "வாடிக்கையாளர் பெயர்"))
        val phone = field(tr("Phone number (optional)", "දුරකථන අංකය (අත්‍යවශ්‍ය නැත)", "தொலைபேசி எண் (விருப்பம்)"))
        root.addView(customer); root.addView(phone)
        root.addView(text(tr("Select items and enter quantities", "කෑම වර්ග තෝරා ප්‍රමාණය ඇතුළත් කරන්න", "உணவுகளைத் தேர்ந்தெடுத்து அளவை உள்ளிடவும்"), 15f, true))
        val quantities = mutableListOf<Pair<JSONObject, EditText>>()
        menu.forEach { item ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
            val price = item.optDouble("price", 0.0)
            val label = text("${item.optString("name")}  (LKR ${"%.2f".format(price)})", 14f).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            val qty = field("Qty", true).apply { setText("0"); layoutParams = LinearLayout.LayoutParams(90, -2) }
            row.addView(label); row.addView(qty); root.addView(row); quantities.add(item to qty)
        }
        val totalLabel = text("Subtotal: LKR 0.00", 17f, true)
        root.addView(totalLabel)
        val discount = field(tr("Discount (amount or %)", "වට්ටම (මුදල හෝ %)", "தள்ளுபடி (தொகை அல்லது %)"), true)
        val discountType = Spinner(this).apply { adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Fixed LKR", "Percentage %")) }
        root.addView(discountType); root.addView(discount)
        val finalLabel = text("Discount: LKR 0.00\nTotal: LKR 0.00", 17f, true); root.addView(finalLabel)
        fun calculate(): Triple<Double, Double, Double> {
            val sub = quantities.sumOf { (item, qty) -> (qty.text.toString().toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) * item.optDouble("price", 0.0) }
            val raw = discount.text.toString().toDoubleOrNull() ?: 0.0
            val off = (if (discountType.selectedItemPosition == 1) sub * raw / 100.0 else raw).coerceIn(0.0, sub)
            return Triple(sub, off, sub - off)
        }
        val update = { val (sub, off, total) = calculate(); totalLabel.text = "Subtotal: LKR ${"%.2f".format(sub)}\nDiscount: LKR ${"%.2f".format(off)}\nTotal: LKR ${"%.2f".format(total)}" }
        quantities.forEach { (_, q) -> q.addTextChangedListener(SimpleWatcher { update() }) }
        discount.addTextChangedListener(SimpleWatcher { update() }); discountType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p: AdapterView<*>?) {}
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { update() }
        }
        root.addView(button(tr("Save order", "ඇණවුම සුරකින්න", "ஆர்டரை சேமிக்கவும்")) {
            if (customer.text.toString().isBlank()) { customer.error = tr("Enter customer name", "නම ඇතුළත් කරන්න", "பெயரை உள்ளிடவும்"); return@button }
            val (sub, off, total) = calculate()
            val lines = quantities.filter { (it.second.text.toString().toDoubleOrNull() ?: 0.0) > 0.0 }.joinToString("\n") { (item, qty) ->
                val q = qty.text.toString().toDoubleOrNull() ?: 0.0
                "${item.optString("name")} x ${"%.0f".format(q)} = LKR ${"%.2f".format(q * item.optDouble("price"))}"
            }
            if (lines.isBlank()) { Toast.makeText(this, tr("Select at least one item", "අවම වශයෙන් කෑමක් තෝරන්න", "குறைந்தது ஒரு உணவைத் தேர்ந்தெடுக்கவும்"), Toast.LENGTH_SHORT).show(); return@button }
            val o = JSONObject().put("customer", customer.text.toString()).put("phone", phone.text.toString()).put("items", lines)
                .put("subtotal", sub).put("discount", off).put("total", total).put("status", "Pending")
                .put("date", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
            orders.add(o); save(); showOrders()
        })
        root.addView(button(tr("Back", "ආපසු", "பின்")) { showHome() })
    }

    private fun showOrders() {
        base(tr("Orders", "ඇණවුම්", "ஆர்டர்கள்"))
        if (orders.isEmpty()) root.addView(text(tr("No orders yet", "තවම ඇණවුම් නැත", "ஆர்டர்கள் இல்லை")))
        orders.forEach { o ->
            val block = "${o.optString("customer")}  •  ${o.optString("phone")}\n${o.optString("items")}\nSubtotal: LKR ${"%.2f".format(o.optDouble("subtotal"))} | Discount: LKR ${"%.2f".format(o.optDouble("discount"))}\nTOTAL: LKR ${"%.2f".format(o.optDouble("total"))}\nStatus: ${o.optString("status")}"
            root.addView(text(block, 14f, true))
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val status = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Pending", "Preparing", "Ready", "Completed")); setSelection(listOf("Pending", "Preparing", "Ready", "Completed").indexOf(o.optString("status")).coerceAtLeast(0)) }
            status.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(p: AdapterView<*>?) {}
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { o.put("status", listOf("Pending", "Preparing", "Ready", "Completed")[pos]); save() }
            }
            row.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(button("WhatsApp bill") { shareBill(o) }); root.addView(row)
            root.addView(text("────────────────────────", 12f))
        }
        root.addView(button(tr("Back", "ආපසු", "பின்")) { showHome() })
    }

    private fun shareBill(o: JSONObject) {
        val bill = "Tasty Home Madina Kitchen\nCustomer: ${o.optString("customer")}\n${o.optString("items")}\nSubtotal: LKR ${"%.2f".format(o.optDouble("subtotal"))}\nDiscount: LKR ${"%.2f".format(o.optDouble("discount"))}\nTOTAL: LKR ${"%.2f".format(o.optDouble("total"))}\nThank you!"
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, bill); setPackage("com.whatsapp") }
        try { startActivity(intent) } catch (_: Exception) { val fallback = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, bill) }; startActivity(Intent.createChooser(fallback, "Share bill")) }
    }

    private fun manageMenu() {
        base(tr("Menu items and prices", "කෑම වර්ග සහ මිල", "உணவு வகைகள் மற்றும் விலைகள்"))
        menu.forEachIndexed { index, item ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
            val label = text("${item.optString("name")} — LKR ${"%.2f".format(item.optDouble("price"))}", 14f).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            row.addView(label); row.addView(button("Edit") { editMenuItem(index) }); row.addView(button("×") { menu.removeAt(index); save(); manageMenu() }); root.addView(row)
        }
        root.addView(button(tr("+ Add food item", "+ කෑමක් එකතු කරන්න", "+ உணவு சேர்க்கவும்")) { editMenuItem(-1) })
        root.addView(button(tr("Back", "ආපසු", "பின்")) { showHome() })
    }

    private fun editMenuItem(index: Int) {
        val item = if (index >= 0) menu[index] else JSONObject()
        base(if (index >= 0) "Edit menu item" else "Add menu item")
        val name = field("Food item name").apply { setText(item.optString("name")) }
        val price = field("Price in LKR", true).apply { if (item.has("price")) setText(item.optDouble("price").toString()) }
        root.addView(name); root.addView(price)
        root.addView(button("Save") {
            val p = price.text.toString().toDoubleOrNull()
            if (name.text.isBlank() || p == null || p < 0) { Toast.makeText(this, "Enter item name and valid price", Toast.LENGTH_SHORT).show(); return@button }
            val updated = JSONObject().put("name", name.text.toString()).put("price", p)
            if (index >= 0) menu[index] = updated else menu.add(updated)
            save(); manageMenu()
        })
        root.addView(button("Cancel") { manageMenu() })
    }

    private fun summary() {
        base(tr("Daily sales summary", "දෛනික විකුණුම් වාර්තාව", "தினசரி விற்பனை அறிக்கை"))
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val todays = orders.filter { it.optString("date") == today }
        val sales = todays.sumOf { it.optDouble("total") }
        val completed = todays.filter { it.optString("status") == "Completed" }.sumOf { it.optDouble("total") }
        root.addView(text("Orders: ${todays.size}\nSales: LKR ${"%.2f".format(sales)}\nCompleted orders: ${todays.count { it.optString("status") == "Completed" }}\nCompleted sales: LKR ${"%.2f".format(completed)}", 18f, true))
        root.addView(button(tr("Back", "ආපසු", "பின்")) { showHome() })
    }
}

private class SimpleWatcher(val changed: () -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed() }
    override fun afterTextChanged(s: android.text.Editable?) {}
}
