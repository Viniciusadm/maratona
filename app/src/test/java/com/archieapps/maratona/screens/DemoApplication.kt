package com.archieapps.maratona.screens

import android.graphics.BitmapFactory
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.asImage
import coil3.decode.DataSource
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import com.archieapps.maratona.AppContainer
import com.archieapps.maratona.MaratonaApplication
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class DemoApplication : MaratonaApplication() {
    override fun createContainer() = AppContainer(this, OkHttpClient.Builder().addInterceptor(FixtureInterceptor()).build())

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(coil3.intercept.Interceptor { chain ->
                    val request = chain.request
                    val id = request.data.toString().substringBeforeLast("/capa.png", "").substringAfterLast('/')
                    val bytes = javaClass.getResource("/covers/$id.png")?.readBytes()
                    if (bytes == null) ErrorResult(null, request, IllegalStateException("no cover"))
                    else SuccessResult(BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImage(), request, DataSource.MEMORY)
                })
            }
            .build()
}

class FixtureInterceptor : Interceptor {
    private val shift = ChronoUnit.DAYS.between(LocalDate.of(2026, 12, 16), LocalDate.now())
    private val timestamp = Regex("\\d{4}-\\d{2}-\\d{2}(?=T\\d{2}:)")

    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url
        val path = url.encodedPath
        return when {
            path == "/api/auth/session" -> json(chain, """{"user":{}}""")
            path.startsWith("/api/trpc/") -> trpc(chain, path.substringAfterLast('/'), url.queryParameter("input").orEmpty())
            else -> reply(chain, 404, ByteArray(0), "text/plain")
        }
    }

    private fun trpc(chain: Interceptor.Chain, procedure: String, input: String): Response {
        if (chain.request().method != "GET") return json(chain, """{"result":{"data":{"json":null}}}""")
        val reading = Regex("\"desafioId\":\"([a-z0-9]+)\"").find(input)?.groupValues?.get(1)
        val body = reading?.let { resource("fixtures/$procedure@$it.json") } ?: resource("fixtures/$procedure.json")
            ?: return json(chain, """{"error":{"json":{"message":"","data":{"code":"NOT_FOUND"}}}}""", 404)
        val shifted = timestamp.replace(body.decodeToString()) { LocalDate.parse(it.value).plusDays(shift).toString() }
        return json(chain, """{"result":{"data":{"json":$shifted}}}""")
    }

    private fun resource(name: String): ByteArray? = javaClass.getResource("/$name")?.readBytes()

    private fun json(chain: Interceptor.Chain, text: String, code: Int = 200) = reply(chain, code, text.toByteArray(), "application/json")

    private fun reply(chain: Interceptor.Chain, code: Int, bytes: ByteArray, type: String): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("")
            .body(bytes.toResponseBody(type.toMediaType()))
            .build()
}
