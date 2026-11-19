package com.example.mezany

/**
 * Human-review QA export. Includes no image bytes, URI, filename, identity,
 * nationality, location, body data or meal diary.
 * Quoted + escaped cells, including a defensive spreadsheet formula guard.
 */
internal fun photoQaCsv(samples:List<PhotoQaSample>):String {
    require(samples.size<=PHOTO_QA_LIMIT)
    fun csvCell(value:String):String {
        val first=value.trimStart().firstOrNull()
        val safe=if(first=='=' || first=='+' || first=='-' || first=='@') "'"+value else value
        return "\""+safe.replace("\"","\"\"")+"\""
    }
    val header=listOf(
        "sample","reference","guess_1","guess_2","guess_3",
        "guess_4","guess_5","guess_6","guess_7","guess_8",
        "elapsed_ms","reviewed_at_ms","rule_version"
    )
    val lines=mutableListOf(header.joinToString(","))
    samples.forEachIndexed { i,sample ->
        val cols=listOf((i+1).toString(),sample.truth) +
            (0 until 8).map{sample.suggested.getOrNull(it).orEmpty()} +
            listOf(
                sample.elapsedMs.toString(),
                sample.reviewedAtMs.toString(),
                sample.ruleVersion
            )
        lines.add(cols.joinToString(",") { csvCell(it) })
    }
    return lines.joinToString("\r\n",postfix="\r\n")
}
