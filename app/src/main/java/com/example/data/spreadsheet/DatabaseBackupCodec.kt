package com.example.data.spreadsheet

import com.example.data.model.Bill
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.DatabaseBackupPackage
import com.example.data.model.Member
import com.example.data.model.Rembug
import org.json.JSONArray
import org.json.JSONObject

object DatabaseBackupCodec {

    fun encode(pkg: DatabaseBackupPackage): String {
        val root = JSONObject().apply {
            put("app", "TagihKu")
            put("version", 1)
            put("exportedAtMillis", pkg.exportedAtMillis)
            put("exportedBy", pkg.exportedBy)
            put(
                "rembug",
                JSONArray().apply {
                    pkg.rembugList.forEach { r ->
                        put(
                            JSONObject().apply {
                                put("id", r.id)
                                put("code", r.code)
                                put("name", r.name)
                                put("village", r.village)
                                put("meetingDay", r.meetingDay)
                                put("meetingTime", r.meetingTime)
                                put("location", r.location)
                                put("leaderName", r.leaderName)
                                put("notes", r.notes)
                                put("reminderEnabled", r.reminderEnabled)
                                put("updatedAtMillis", r.updatedAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "members",
                JSONArray().apply {
                    pkg.members.forEach { m ->
                        put(
                            JSONObject().apply {
                                put("id", m.id)
                                put("memberCode", m.memberCode)
                                put("fullName", m.fullName)
                                put("phone", m.phone)
                                put("village", m.village)
                                put("rembugId", m.rembugId)
                                put("rembugName", m.rembugName)
                                put("address", m.address)
                                put("notes", m.notes)
                                put("updatedAtMillis", m.updatedAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "bills",
                JSONArray().apply {
                    pkg.bills.forEach { b ->
                        put(
                            JSONObject().apply {
                                put("id", b.id)
                                put("memberId", b.memberId)
                                put("memberCode", b.memberCode)
                                put("memberName", b.memberName)
                                put("memberPhone", b.memberPhone)
                                put("village", b.village)
                                put("groupName", b.groupName)
                                put("purpose", b.purpose)
                                put("title", b.title)
                                put("amount", b.amount)
                                put("dueDateMillis", b.dueDateMillis)
                                put("reminderTimeMillis", b.reminderTimeMillis)
                                put("status", b.status)
                                put("source", b.source)
                                put("reminderEnabled", b.reminderEnabled)
                                put("notes", b.notes)
                                if (b.paidAtMillis != null) put("paidAtMillis", b.paidAtMillis)
                                put("updatedAtMillis", b.updatedAtMillis)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    fun decode(rawJson: String): Result<DatabaseBackupPackage> = runCatching {
        val root = JSONObject(rawJson.removePrefix("\uFEFF").trim())
        val rembugArr = root.optJSONArray("rembug") ?: JSONArray()
        val rembugList = (0 until rembugArr.length()).mapNotNull { idx ->
            val o = rembugArr.optJSONObject(idx) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            val name = o.optString("name").trim()
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            Rembug(
                id = id,
                code = o.optString("code"),
                name = name,
                village = o.optString("village"),
                meetingDay = o.optString("meetingDay", "Senin"),
                meetingTime = o.optString("meetingTime", "09:00"),
                location = o.optString("location"),
                leaderName = o.optString("leaderName"),
                notes = o.optString("notes"),
                reminderEnabled = o.optBoolean("reminderEnabled", true),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }

        val memberArr = root.optJSONArray("members") ?: JSONArray()
        val members = (0 until memberArr.length()).mapNotNull { idx ->
            val o = memberArr.optJSONObject(idx) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            val name = o.optString("fullName").trim()
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            Member(
                id = id,
                memberCode = o.optString("memberCode"),
                fullName = name,
                phone = o.optString("phone"),
                village = o.optString("village"),
                rembugId = o.optString("rembugId"),
                rembugName = o.optString("rembugName"),
                address = o.optString("address"),
                notes = o.optString("notes"),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }

        val billArr = root.optJSONArray("bills") ?: JSONArray()
        val bills = (0 until billArr.length()).mapNotNull { idx ->
            val o = billArr.optJSONObject(idx) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            val memberName = o.optString("memberName").trim()
            if (id.isEmpty() || memberName.isEmpty()) return@mapNotNull null
            Bill(
                id = id,
                memberId = o.optString("memberId"),
                memberCode = o.optString("memberCode"),
                memberName = memberName,
                memberPhone = o.optString("memberPhone"),
                village = o.optString("village"),
                groupName = o.optString("groupName"),
                purpose = o.optString("purpose", "TAGIHAN"),
                title = o.optString("title", "Tagihan Anggota"),
                amount = o.optLong("amount", 0L),
                dueDateMillis = o.optLong("dueDateMillis", System.currentTimeMillis()),
                reminderTimeMillis = o.optLong("reminderTimeMillis", 0L),
                status = BillStatus.fromRaw(o.optString("status")).name,
                source = BillSource.fromRaw(o.optString("source")).name,
                reminderEnabled = o.optBoolean("reminderEnabled", true),
                notes = o.optString("notes"),
                paidAtMillis = if (o.has("paidAtMillis") && !o.isNull("paidAtMillis")) {
                    o.optLong("paidAtMillis")
                } else null,
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }

        DatabaseBackupPackage(
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            exportedBy = root.optString("exportedBy", "Admin"),
            rembugList = rembugList,
            members = members,
            bills = bills
        )
    }
}
