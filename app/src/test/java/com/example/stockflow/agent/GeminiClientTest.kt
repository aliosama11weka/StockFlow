package com.example.stockflow.agent

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiClientTest {

    @Test
    fun generate_failsFastWhenApiKeyBlank() = runTest {
        val client = GeminiClient(apiKey = "")
        val res = client.generate("sys", listOf(LlmMessage.User("Hi")), emptyList())
        assertTrue(res is LlmResponse.Error)
        assertTrue((res as LlmResponse.Error).message.contains("Missing Gemini API key"))
    }

    @Test
    fun parseSuccessResponse_parsesFunctionCallAndText() {
        val client = GeminiClient(apiKey = "test-key")

        val fnJson = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "functionCall": {
                      "id": "call_123",
                      "name": "adjust_stock",
                      "args": { "sku": "TS-001", "type": "IN", "quantity": 5 }
                    },
                    "thoughtSignature": "sig_abc"
                  }]
                }
              }]
            }
        """.trimIndent()
        val fnRes = client.parseSuccessResponse(fnJson)
        assertTrue(fnRes is LlmResponse.ToolCalls)
        val call = (fnRes as LlmResponse.ToolCalls).calls.single()
        assertEquals("adjust_stock", call.name)
        assertEquals("call_123", call.id)
        assertEquals("sig_abc", call.thoughtSignature)
        assertEquals("TS-001", call.arguments["sku"])
        assertEquals(5, (call.arguments["quantity"] as Number).toInt())

        val body = client.buildRequestBody(
            "sys",
            listOf(
                LlmMessage.User("Hi"),
                LlmMessage.ModelToolCalls(listOf(call)),
                LlmMessage.ToolResult("adjust_stock", "OK", callId = call.id)
            ),
            emptyList()
        )
        val contents = body.getAsJsonArray("contents")
        val modelPart = contents[1].asJsonObject.getAsJsonArray("parts")[0].asJsonObject
        assertEquals("sig_abc", modelPart.get("thoughtSignature").asString)
        assertEquals("call_123", modelPart.getAsJsonObject("functionCall").get("id").asString)
        val fnResp = contents[2].asJsonObject.getAsJsonArray("parts")[0].asJsonObject.getAsJsonObject("functionResponse")
        assertEquals("call_123", fnResp.get("id").asString)

        val textJson = """
            {
              "candidates": [{
                "content": {
                  "parts": [{ "text": "Stock summary ready." }]
                }
              }]
            }
        """.trimIndent()
        val textRes = client.parseSuccessResponse(textJson)
        assertEquals(LlmResponse.Text("Stock summary ready."), textRes)
    }

    @Test
    fun generate_handlesHttpErrorCleanly() = runTest {
        val mockHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body("""{"error":{"message":"API key not valid"}}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val client = GeminiClient(apiKey = "bad-key", httpClient = mockHttp)
        val res = client.generate("sys", listOf(LlmMessage.User("hello")), emptyList())
        assertTrue(res is LlmResponse.Error)
        assertTrue((res as LlmResponse.Error).message.contains("API key not valid"))
    }
}
