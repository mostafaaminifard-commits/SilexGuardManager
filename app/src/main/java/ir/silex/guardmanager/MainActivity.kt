package ir.silex.guardmanager

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class MainActivity : Activity() {

    private val axes = listOf("روستایی", "غرب", "شرق", "مرکز", "جنوب", "صدرا")
    private val prefs by lazy { getSharedPreferences("silex_manager", MODE_PRIVATE) }
    private var selectedAxis: String? = null
    private lateinit var root: LinearLayout

    private data class Site(
        val id: Long,
        val name: String,
        val phone: String,
        val time: String,
        val axis: String
    )

    private val teal = Color.rgb(0, 91, 82)
    private val gold = Color.rgb(224, 164, 24)
    private val ink = Color.rgb(32, 45, 50)
    private val pale = Color.rgb(245, 248, 248)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = teal
        window.navigationBarColor = Color.rgb(20, 35, 35)
        showHome()
    }

    private fun baseScreen(): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pale)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(18), dp(16), dp(16))
        }
        return root
    }

    private fun addHeader(title: String, subtitle: String? = null) {
        val heading = TextView(this).apply {
            text = title
            textSize = 25f
            setTextColor(teal)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }
        root.addView(heading, matchWrap())
        if (subtitle != null) {
            val sub = TextView(this).apply {
                text = subtitle
                textSize = 14f
                setTextColor(ink)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(18))
            }
            root.addView(sub, matchWrap())
        }
    }

    private fun showHome() {
        selectedAxis = null
        baseScreen()
        addHeader("Silex Guard Manager", "سامانه مدیریت زمان‌بندی فعال‌سازی دزدگیرهای Silex SG8")
        val count = allSites().size
        val summary = TextView(this).apply {
            text = "تعداد محل‌های ثبت‌شده: $count از ۲۵۴"
            textSize = 16f
            setTextColor(ink)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(18))
        }
        root.addView(summary, matchWrap())

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        axes.forEach { axis ->
            val n = allSites().count { it.axis == axis }
            val card = Button(this).apply {
                text = "$axis     •     $n محل"
                textSize = 18f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal))
                setPadding(dp(12), dp(16), dp(12), dp(16))
                setOnClickListener { showAxis(axis) }
            }
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
            list.addView(card, params)
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        val note = TextView(this).apply {
            text = "ارسال پیامک و اجرای زمان‌بندی خودکار هنوز فعال نشده است."
            textSize = 12f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        }
        root.addView(note, matchWrap())
        setContentView(root)
    }

    private fun showAxis(axis: String) {
        selectedAxis = axis
        baseScreen()
        addHeader("محور $axis", "ثبت و مدیریت محل‌های این محور")
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val back = Button(this).apply {
            text = "بازگشت"
            isAllCaps = false
            setOnClickListener { showHome() }
        }
        val add = Button(this).apply {
            text = "افزودن محل"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal))
            setOnClickListener { showSiteDialog(axis, null) }
        }
        actions.addView(back, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(6) })
        actions.addView(add, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(6) })
        root.addView(actions, matchWrap())

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, 0)
        }
        val sites = allSites().filter { it.axis == axis }.sortedBy { it.name }
        if (sites.isEmpty()) {
            val empty = TextView(this).apply {
                text = "هنوز محلی در این محور ثبت نشده است.\nبرای شروع «افزودن محل» را انتخاب کنید."
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(ink)
                setPadding(dp(12), dp(40), dp(12), dp(40))
            }
            list.addView(empty, matchWrap())
        } else {
            sites.forEach { site ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(Color.WHITE)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    elevation = dp(2).toFloat()
                }
                val name = TextView(this).apply {
                    text = site.name
                    textSize = 18f
                    setTextColor(teal)
                }
                val details = TextView(this).apply {
                    text = "شماره: ${site.phone}\nساعت فعال‌سازی: ${site.time}"
                    textSize = 14f
                    setTextColor(ink)
                    setPadding(0, dp(6), 0, dp(8))
                }
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val edit = Button(this).apply {
                    text = "ویرایش"
                    isAllCaps = false
                    setOnClickListener { showSiteDialog(axis, site) }
                }
                val delete = Button(this).apply {
                    text = "حذف"
                    isAllCaps = false
                    setOnClickListener { confirmDelete(site) }
                }
                row.addView(edit, LinearLayout.LayoutParams(0, dp(44), 1f))
                row.addView(delete, LinearLayout.LayoutParams(0, dp(44), 1f))
                card.addView(name, matchWrap())
                card.addView(details, matchWrap())
                card.addView(row, matchWrap())
                list.addView(card, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) })
            }
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun showSiteDialog(axis: String, existing: Site?) {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val nameInput = EditText(this).apply {
            hint = "نام محل"
            setText(existing?.name ?: "")
            textSize = 16f
        }
        val phoneInput = EditText(this).apply {
            hint = "شماره سیم‌کارت دزدگیر"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            setText(existing?.phone ?: "")
            textSize = 16f
        }
        var chosenTime = existing?.time ?: "08:00"
        val timeButton = Button(this).apply {
            text = "ساعت فعال‌سازی: $chosenTime"
            isAllCaps = false
            setOnClickListener {
                val parts = chosenTime.split(":")
                TimePickerDialog(this@MainActivity, { _, hour, minute ->
                    chosenTime = String.format("%02d:%02d", hour, minute)
                    text = "ساعت فعال‌سازی: $chosenTime"
                }, parts[0].toInt(), parts[1].toInt(), true).show()
            }
        }
        form.addView(nameInput, matchWrap())
        form.addView(phoneInput, matchWrap())
        form.addView(timeButton, matchWrap())
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "افزودن محل به محور $axis" else "ویرایش محل")
            .setView(form)
            .setNegativeButton("انصراف", null)
            .setPositiveButton("ذخیره", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val name = nameInput.text.toString().trim()
                        val phone = phoneInput.text.toString().trim()
                        if (name.isEmpty() || phone.isEmpty()) {
                            Toast.makeText(this, "نام محل و شماره تلفن را وارد کنید.", Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        val updated = Site(
                            existing?.id ?: System.currentTimeMillis(),
                            name, phone, chosenTime, axis
                        )
                        saveSite(updated)
                        dialog.dismiss()
                        showAxis(axis)
                    }
                }
                dialog.show()
            }
    }

    private fun confirmDelete(site: Site) {
        AlertDialog.Builder(this)
            .setTitle("حذف محل")
            .setMessage("«${site.name}» حذف شود؟")
            .setNegativeButton("انصراف", null)
            .setPositiveButton("حذف") { _, _ ->
                val remaining = allSites().filterNot { it.id == site.id }
                writeSites(remaining)
                showAxis(site.axis)
            }
            .show()
    }

    private fun allSites(): List<Site> {
        val array = try { JSONArray(prefs.getString("sites", "[]")) } catch (_: Exception) { JSONArray() }
        val result = mutableListOf<Site>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            result.add(Site(
                o.optLong("id"), o.optString("name"), o.optString("phone"),
                o.optString("time", "08:00"), o.optString("axis")
            ))
        }
        return result
    }

    private fun saveSite(site: Site) {
        val sites = allSites().filterNot { it.id == site.id } + site
        writeSites(sites)
    }

    private fun writeSites(sites: List<Site>) {
        val array = JSONArray()
        sites.forEach { site ->
            array.put(JSONObject().apply {
                put("id", site.id)
                put("name", site.name)
                put("phone", site.phone)
                put("time", site.time)
                put("axis", site.axis)
            })
        }
        prefs.edit().putString("sites", array.toString()).apply()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
