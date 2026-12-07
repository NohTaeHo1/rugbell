package com.rugbell.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Reads a wallet's token accounts straight from Solana mainnet, from the phone itself.
 * No key is involved: this is the public JSON-RPC endpoint. (The same endpoint refuses requests
 * coming from Cloudflare Workers, so the proxy cannot do this for the app; see README, Limits.)
 */
class SolanaRpc(private val url: String = DEFAULT_URL) {

    private suspend fun call(method: String, params: JSONArray): JSONObject = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("content-type", "application/json")
        conn.setRequestProperty("accept", "application/json")
        try {
            val payload = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method).put("params", params)
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw ApiException("rpc HTTP $code")
            val j = JSONObject(body)
            j.optJSONObject("error")?.let { throw ApiException("rpc " + it.optString("message").take(120)) }
            j
        } finally {
            conn.disconnect()
        }
    }

    private fun parsed() = JSONObject().put("encoding", "jsonParsed").put("commitment", "confirmed")

    /** Mints of the wallet's token accounts under one token program that hold a non-zero balance. */
    suspend fun mints(owner: String, programId: String): List<String> =
        mintsWithBalance(call("getTokenAccountsByOwner", JSONArray().put(owner).put(JSONObject().put("programId", programId)).put(parsed())))

    /** Token and Token-2022 balances together. */
    suspend fun holdings(owner: String): List<String> = TOKEN_PROGRAMS.flatMap { mints(owner, it) }.distinct()

    /** Seeker Genesis Tokens: Token-2022 mints in the wallet whose TokenGroupMember extension points at the SGT group. */
    suspend fun seekerGenesis(owner: String): List<String> {
        val held = mints(owner, TOKEN_2022_PROGRAM).distinct().take(100)
        if (held.isEmpty()) return emptyList()
        return sgtMembers(call("getMultipleAccounts", JSONArray().put(JSONArray(held)).put(parsed())), held)
    }

    companion object {
        const val DEFAULT_URL = "https://api.mainnet-beta.solana.com"
        const val TOKEN_PROGRAM = "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        const val TOKEN_2022_PROGRAM = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb"
        val TOKEN_PROGRAMS = listOf(TOKEN_PROGRAM, TOKEN_2022_PROGRAM)
        /** Seeker Genesis Token group (docs.solanamobile.com) */
        const val SGT_GROUP = "GT22s89nU4iWFkNXj1Bw6uYhJJWDRPpShHt4Bk8f99Te"

        /** getTokenAccountsByOwner (jsonParsed) -> mints whose raw amount is above zero. */
        fun mintsWithBalance(resp: JSONObject): List<String> {
            val out = mutableListOf<String>()
            resp.optJSONObject("result")?.optJSONArray("value")?.forEachObject { acc ->
                val info = acc.optJSONObject("account")?.optJSONObject("data")?.optJSONObject("parsed")?.optJSONObject("info")
                    ?: return@forEachObject
                val raw = info.optJSONObject("tokenAmount")?.optString("amount").orEmpty()
                val mint = info.optString("mint")
                if (mint.isNotBlank() && raw.any { it in '1'..'9' }) out += mint
            }
            return out
        }

        /** getMultipleAccounts (jsonParsed) over [mints], in the same order -> the mints that are SGT group members. */
        fun sgtMembers(resp: JSONObject, mints: List<String>): List<String> {
            val out = mutableListOf<String>()
            val value = resp.optJSONObject("result")?.optJSONArray("value") ?: return out
            for (i in 0 until minOf(value.length(), mints.size)) {
                val acc = value.optJSONObject(i) ?: continue
                if (acc.optString("owner") != TOKEN_2022_PROGRAM) continue
                val ext = acc.optJSONObject("data")?.optJSONObject("parsed")?.optJSONObject("info")?.optJSONArray("extensions") ?: continue
                var member = false
                ext.forEachObject { e ->
                    if (e.optString("extension") == "tokenGroupMember" && e.optJSONObject("state")?.optString("group") == SGT_GROUP) member = true
                }
                if (member) out += mints[i]
            }
            return out
        }
    }
}
