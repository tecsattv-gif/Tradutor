package com.tecsattv.tradutor

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Guarda as últimas traduções no próprio celular. */
class Historico(ctx: Context) {

    data class Item(val de: String, val para: String, val original: String, val traducao: String, val hora: Long)

    private val prefs = ctx.getSharedPreferences("historico", Context.MODE_PRIVATE)
    private val limite = 300

    fun lista(): List<Item> {
        val arr = try { JSONArray(prefs.getString("itens", "[]")) } catch (e: Exception) { JSONArray() }
        val r = ArrayList<Item>()
        for (k in 0 until arr.length()) {
            val o = arr.optJSONObject(k) ?: continue
            r.add(Item(o.optString("de"), o.optString("para"), o.optString("o"), o.optString("t"), o.optLong("h")))
        }
        return r
    }

    fun adicionar(de: Idioma, para: Idioma, original: String, traducao: String) {
        if (original.isBlank() || traducao.isBlank()) return
        val atual = lista().toMutableList()
        atual.add(Item(de.codigo, para.codigo, original, traducao, System.currentTimeMillis()))
        while (atual.size > limite) atual.removeAt(0)
        val arr = JSONArray()
        for (i in atual) arr.put(JSONObject().apply {
            put("de", i.de); put("para", i.para); put("o", i.original); put("t", i.traducao); put("h", i.hora)
        })
        prefs.edit().putString("itens", arr.toString()).apply()
    }

    fun limpar() = prefs.edit().remove("itens").apply()
}
