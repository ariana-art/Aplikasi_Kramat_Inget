package com.example.data.local

import android.content.Context
import com.example.data.model.sanitizeDocId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BundledDataset(
    val villageCount: Int,
    val rembugEntities: List<RembugEntity>,
    val memberEntities: List<MemberEntity>
)

object BundledDataLoader {
    const val ASSET_FILE_NAME = "data_rembug_anggota.csv"

    suspend fun loadFromAssets(context: Context): Result<BundledDataset> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            parseDesaRembugAnggotaCsv(raw)
        }
    }

    fun parseDesaRembugAnggotaCsv(rawCsv: String): BundledDataset {
        val now = System.currentTimeMillis()
        val lines = rawCsv.removePrefix("\uFEFF")
            .split(Regex("\\r?\\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val rembugMap = LinkedHashMap<String, RembugEntity>()
        val memberMap = LinkedHashMap<String, MemberEntity>()
        val villages = LinkedHashSet<String>()

        var startIndex = 0
        if (lines.isNotEmpty()) {
            val first = lines.first().lowercase()
            if (first.contains("desa") && first.contains("rembug")) {
                startIndex = 1
            }
        }

        var rembugSeq = 0
        var memberSeq = 0
        for (i in startIndex until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size < 3) continue
            val village = cols[0].trim()
            val rembugName = cols[1].trim()
            val memberName = cols[2].trim()
            if (rembugName.isEmpty() || memberName.isEmpty()) continue

            if (village.isNotEmpty()) villages.add(village)

            val rembugKey = "${village.lowercase()}|${rembugName.lowercase()}"
            val rembug = rembugMap.getOrPut(rembugKey) {
                rembugSeq++
                val codePrefix = rembugName.substringBefore('/').trim().takeIf {
                    it.isNotEmpty() && it.length <= 12
                } ?: "RMB-${rembugSeq.toString().padStart(3, '0')}"
                RembugEntity(
                    id = sanitizeDocId("rmb_${village}_${rembugName}", "rmb_$rembugSeq"),
                    code = codePrefix,
                    name = rembugName.take(100),
                    village = village.take(80),
                    meetingDay = "Senin",
                    meetingTime = "09:00",
                    location = if (village.isNotBlank()) "Desa $village" else "",
                    leaderName = "",
                    notes = "",
                    reminderEnabled = false,
                    updatedAtMillis = now
                )
            }

            val memberKey = "$rembugKey|${memberName.lowercase()}"
            if (!memberMap.containsKey(memberKey)) {
                memberSeq++
                val memberCode = "AGT-${memberSeq.toString().padStart(4, '0')}"
                memberMap[memberKey] = MemberEntity(
                    id = sanitizeDocId("mbr_${village}_${rembugName}_${memberName}", "mbr_$memberSeq"),
                    memberCode = memberCode,
                    fullName = memberName.take(120),
                    phone = "",
                    village = village.take(80),
                    rembugId = rembug.id,
                    rembugName = rembug.name,
                    address = if (village.isNotBlank()) "Desa $village" else "",
                    notes = "",
                    updatedAtMillis = now
                )
            }
        }

        return BundledDataset(
            villageCount = villages.size,
            rembugEntities = rembugMap.values.toList(),
            memberEntities = memberMap.values.toList()
        )
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    result.add(sb.toString())
                    sb.setLength(0)
                }
                else -> sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }
}
