package com.example.mezany

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Opt-in local QA storage, separate from the user meal/health database.
 * Persists only human ground truth, search terms, timing and model rule version.
 * Never stores image bytes, image URI, face, name, location or nationality.
 * Android Auto Backup is disabled for the app.
 */
internal object PhotoQaStore {
    private const val PREFS = "mezany_photo_qa_local_results_v1"
    private const val KEY = "results"

    private fun preferences(context:Context) =
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)

    fun load(context:Context):List<PhotoQaSample> {
        val serialized=preferences(context).getString(KEY,null) ?: return emptyList()
        val root=JSONObject(serialized)
        require(root.getInt("schema")==1) {"Unknown photo QA schema"}
        val rows=root.getJSONArray("samples")
        require(rows.length()<=PHOTO_QA_LIMIT) {"Too many photo QA samples"}
        return (0 until rows.length()).map { index ->
            val item=rows.getJSONObject(index)
            val predictions=item.getJSONArray("queries")
            PhotoQaSample(
                truth=item.getString("truth"),
                suggested=(0 until predictions.length()).map { predictions.getString(it) },
                elapsedMs=item.getLong("elapsed_ms"),
                reviewedAtMs=item.getLong("reviewed_at"),
                ruleVersion=item.getString("rule_version")
            )
        }
    }

    fun add(context:Context,sample:PhotoQaSample):List<PhotoQaSample> {
        val updated=load(context)+sample
        require(updated.size<=PHOTO_QA_LIMIT) {"QA sample limit reached"}
        val root=JSONObject().put("schema",1)
        val rows=JSONArray()
        updated.forEach { case ->
            rows.put(JSONObject()
                .put("truth",case.truth)
                .put("queries",JSONArray(case.suggested))
                .put("elapsed_ms",case.elapsedMs)
                .put("reviewed_at",case.reviewedAtMs)
                .put("rule_version",case.ruleVersion))
        }
        root.put("samples",rows)
        check(preferences(context).edit().putString(KEY,root.toString()).commit()) {
            "Cannot persist QA result"
        }
        return updated
    }

    fun clear(context:Context) {
        check(preferences(context).edit().remove(KEY).commit()) {
            "Cannot clear QA results"
        }
    }
}
