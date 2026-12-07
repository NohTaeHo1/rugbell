package com.rugbell

import com.rugbell.data.SolanaRpc
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** Parsing of Solana JSON-RPC responses (shapes as returned by getTokenAccountsByOwner / getMultipleAccounts with jsonParsed). */
class SolanaRpcTest {

    private fun account(mint: String, amount: String) = """
        {"pubkey":"Acc$mint","account":{"lamports":2039280,"owner":"TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA","executable":false,
         "data":{"program":"spl-token","space":165,"parsed":{"type":"account","info":{"isNative":false,"mint":"$mint",
         "owner":"Wallet111","state":"initialized","tokenAmount":{"amount":"$amount","decimals":6,"uiAmount":null,"uiAmountString":"0"}}}}}}
    """.trimIndent()

    @Test
    fun keepsOnlyMintsWithABalance() {
        val resp = JSONObject("""{"jsonrpc":"2.0","id":1,"result":{"context":{"slot":1},"value":[
            ${account("MintA", "1500000")}, ${account("MintEmpty", "0")}, ${account("MintB", "1")}, ${account("MintZeros", "000")}
        ]}}""")
        assertEquals(listOf("MintA", "MintB"), SolanaRpc.mintsWithBalance(resp))
    }

    @Test
    fun emptyOrErrorShapedResponsesGiveNoMints() {
        assertEquals(emptyList<String>(), SolanaRpc.mintsWithBalance(JSONObject("""{"result":{"value":[]}}""")))
        assertEquals(emptyList<String>(), SolanaRpc.mintsWithBalance(JSONObject("""{"error":{"code":-32602,"message":"x"}}""")))
    }

    private fun mintAccount(owner: String, group: String?): String {
        val groupExt = if (group == null) "" else """,{"extension":"tokenGroupMember","state":{"group":"$group","memberNumber":7,"mint":"x"}}"""
        return """
            {"owner":"$owner","data":{"program":"spl-token-2022","parsed":{"type":"mint","info":{"decimals":0,"supply":"1",
             "extensions":[{"extension":"metadataPointer","state":{}}$groupExt]}}}}
        """.trimIndent()
    }

    @Test
    fun findsSeekerGenesisTokensByGroupMembership() {
        val t22 = SolanaRpc.TOKEN_2022_PROGRAM
        val resp = JSONObject("""{"result":{"value":[
            ${mintAccount(t22, SolanaRpc.SGT_GROUP)},
            ${mintAccount(t22, "OtherGroup1111111111111111111111111111111111")},
            null,
            ${mintAccount("SomeOtherProgram111111111111111111111111111", SolanaRpc.SGT_GROUP)},
            ${mintAccount(t22, null)}
        ]}}""")
        assertEquals(listOf("SgtMint"), SolanaRpc.sgtMembers(resp, listOf("SgtMint", "OtherMint", "Missing", "Fake", "Plain")))
    }
}
