package id.huruf.launcher

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/** Cuaca dari Open-Meteo: gratis, tanpa kunci API, tanpa izin lokasi (kota diketik manual). */
object Weather {
    data class Place(val name: String, val lat: Double, val lon: Double)

    fun geocode(city: String): Place? {
        val url = "https://geocoding-api.open-meteo.com/v1/search?count=1&language=id&format=json&name=" +
            URLEncoder.encode(city.trim(), "UTF-8")
        val r = JSONObject(get(url)).optJSONArray("results")?.optJSONObject(0) ?: return null
        return Place(r.getString("name"), r.getDouble("latitude"), r.getDouble("longitude"))
    }

    fun current(lat: Double, lon: Double, fahrenheit: Boolean): String {
        var url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code"
        if (fahrenheit) url += "&temperature_unit=fahrenheit"
        val c = JSONObject(get(url)).getJSONObject("current")
        val t = c.getDouble("temperature_2m").roundToInt()
        val d = describe(c.optInt("weather_code", -1))
        return if (d.isEmpty()) "$t°" else "$t° $d"
    }

    private fun describe(code: Int) = when (code) {
        0 -> "cerah"
        1, 2 -> "cerah berawan"
        3 -> "berawan"
        45, 48 -> "berkabut"
        in 51..57 -> "gerimis"
        in 61..67, in 80..82 -> "hujan"
        in 71..77, 85, 86 -> "salju"
        in 95..99 -> "badai petir"
        else -> ""
    }

    private fun get(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        try {
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
