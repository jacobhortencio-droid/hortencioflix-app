package com.hortencioflix.tv.data

import org.json.JSONArray
import org.json.JSONObject

/** Android backup formats. A Roku export uses a different registry and schema. */
internal object BackupSnapshot {
    const val MAX_BYTES = 8 * 1024 * 1024
    const val APP = "hortencioflix"
    private val profileId = Regex("[A-Za-z0-9_-]{1,64}")

    class Invalid(message: String) : IllegalArgumentException(message)

    data class Snapshot(
        val prefs: Map<String, String>,
        val profiles: Map<String, Map<String, String>>,
    )

    fun envelope(text: String): JSONObject {
        if (text.length > MAX_BYTES) throw Invalid("A cópia é demasiado grande.")
        return try {
            JSONObject(text.trim().removePrefix("\uFEFF"))
        } catch (_: Exception) {
            throw Invalid("O ficheiro não contém uma cópia de segurança válida.")
        }.also {
            if (it.optString("app") != APP) throw Invalid("Este ficheiro não pertence à Hortêncioflix.")
            if (it.has("pairs")) throw Invalid("Esta cópia pertence à Roku. Restaura-a na página de configuração da Roku.")
            if (it.has("enc") && it.optInt("enc") != 1) throw Invalid("A cifra desta cópia não é suportada.")
        }
    }

    fun decode(root: JSONObject): Snapshot {
        if (root.has("enc")) throw Invalid("A cópia ainda está cifrada.")
        val version = if (root.has("v")) root.optInt("v", -1) else 1
        if (version !in 1..2) throw Invalid("Esta versão da cópia não é suportada.")
        val prefs = strings(root.optJSONObject("prefs"))
        val profiles = if (version == 2) {
            val group = root.optJSONObject("profilePrefs") ?: throw Invalid("Faltam os dados dos perfis.")
            val declared = profileMetadata(prefs["profiles"])
            group.keys().asSequence().associateWith { id ->
                if (id == "main" || !validProfileId(id) || id !in declared) throw Invalid("A cópia contém um perfil inválido.")
                strings(group.optJSONObject(id))
            }
        } else emptyMap()
        profileMetadata(prefs["profiles"])
        if (prefs.isEmpty() && profiles.values.all { it.isEmpty() }) throw Invalid("A cópia não contém definições.")
        return Snapshot(prefs, profiles)
    }

    fun validProfileId(id: String): Boolean = profileId.matches(id)

    fun profileMetadata(raw: String?): Map<String, JSONObject> {
        if (raw == null) return emptyMap()
        try {
            val entries = JSONArray(raw)
            val result = linkedMapOf<String, JSONObject>()
            for (index in 0 until entries.length()) {
                val value = entries.getJSONObject(index)
                val id = value.getString("id")
                if (!validProfileId(id) || result.put(id, value) != null) throw Invalid("A lista de perfis contém entradas inválidas.")
            }
            return result
        } catch (invalid: Invalid) {
            throw invalid
        } catch (_: Exception) {
            throw Invalid("Não foi possível ler os perfis da cópia.")
        }
    }

    private fun strings(values: JSONObject?): Map<String, String> {
        if (values == null) throw Invalid("Faltam as definições da cópia.")
        return values.keys().asSequence().associateWith { key ->
            if (key.isEmpty() || values.opt(key) !is String) throw Invalid("A cópia contém uma definição inválida.")
            values.getString(key)
        }
    }
}
