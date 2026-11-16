package com.islamsenegal.data.remote

import androidx.paging.PagingSource
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.models.WrittenFatwaThemeRef
import com.islamsenegal.data.paging.WrittenFatwaPagingSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Payloads copied from the backend's FatwaController responses (#406). */
class WrittenFatawaApiTest {
    private val homeJson =
        """
        {"themes":[{"id":3,"name":"Prière","slug":"priere","iconUrl":"https://img/medium/2026/09/01/priere.png","questionsCount":12},
                   {"id":4,"name":"Jeûne","slug":"jeune","iconUrl":null,"questionsCount":3}],
         "recentQuestions":[{"id":41,"title":"Prier assis","theme":{"id":9,"name":"Prière du malade","slug":"priere-du-malade"}}]}
        """.trimIndent()

    private val themeJson =
        """
        {"theme":{"id":9,"name":"Prière du malade","slug":"priere-du-malade","iconUrl":null,"questionsCount":2,
                  "parent":{"id":3,"name":"Prière","slug":"priere"}},
         "childThemes":[]}
        """.trimIndent()

    private val questionJson =
        """
        {"id":41,"title":"Prier assis","question":"Puis-je prier assis ?","answer":"<div>Oui.</div>","reference":null,
         "publishedAt":"2026-09-10T08:00:00+02:00",
         "theme":{"id":9,"name":"Prière du malade","slug":"priere-du-malade","parent":{"id":3,"name":"Prière","slug":"priere"}},
         "related":[{"id":40,"title":"Prier couché","theme":{"id":9,"name":"Prière du malade","slug":"priere-du-malade"}}]}
        """.trimIndent()

    private fun summaries(vararg ids: Int): String =
        ids.joinToString(prefix = "[", postfix = "]") {
            """{"id":$it,"title":"Question $it","theme":{"id":3,"name":"Prière","slug":"priere"}}"""
        }

    private fun api(
        status: HttpStatusCode = HttpStatusCode.OK,
        respond: (Url) -> Pair<String, Map<String, String>>,
    ): IslamSenegalApi {
        val engine =
            MockEngine { request ->
                val (body, headers) = respond(request.url)
                respond(
                    body,
                    status = status,
                    headers =
                        Headers.build {
                            append(HttpHeaders.ContentType, "application/json")
                            headers.forEach { (name, value) -> append(name, value) }
                        },
                )
            }
        return IslamSenegalApi(HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
    }

    private fun pageHeaders(
        total: Int,
        pages: Int,
    ) = mapOf("X-IS-Total" to "$total", "X-IS-ItemPerPage" to "20", "X-IS-TotalPages" to "$pages")

    @Test
    fun homeDecodesThemesWithOptionalIconsAndRecentSummaries() =
        runTest {
            var path = ""
            val home =
                api {
                    path = it.encodedPath
                    homeJson to emptyMap()
                }.fetchWrittenFatawasHome()

            assertEquals("/api/fatawas/home", path)
            assertEquals(listOf("priere", "jeune"), home.themes.map { it.slug })
            assertEquals("https://img/medium/2026/09/01/priere.png", home.themes[0].iconUrl)
            assertNull(home.themes[1].iconUrl)
            assertEquals(12, home.themes[0].questionsCount)
            assertEquals(WrittenFatwaThemeRef("Prière du malade", "priere-du-malade"), home.recentQuestions.single().theme)
        }

    @Test
    fun themeAndQuestionDecodeWithoutUnusedFields() =
        runTest {
            val client =
                api {
                    if (it.encodedPath.startsWith("/api/fatawas/themes/")) {
                        themeJson to emptyMap()
                    } else {
                        questionJson to
                            emptyMap()
                    }
                }

            val theme = client.fetchWrittenFatwaTheme("priere-du-malade")
            assertEquals("Prière du malade", theme.theme.name)
            assertEquals(2, theme.theme.questionsCount)
            assertEquals(emptyList(), theme.childThemes)

            val fatwa = client.fetchWrittenFatwa(41)
            assertEquals("<div>Oui.</div>", fatwa.answer)
            assertNull(fatwa.reference)
            assertEquals(WrittenFatwaThemeRef("Prière du malade", "priere-du-malade"), fatwa.theme)
            assertEquals(listOf(40), fatwa.related.map { it.id })
        }

    @Test
    fun listsSendPageAndQueryAndReadTheTotal() =
        runTest {
            val urls = mutableListOf<Url>()
            val client =
                api {
                    urls += it
                    summaries(1, 2) to pageHeaders(total = 42, pages = 3)
                }

            val page = client.fetchWrittenFatwaThemeQuestions("priere", page = 2)
            client.searchWrittenFatawas("100%", page = 1)

            assertEquals(42, page.totalItems)
            assertEquals(3, page.totalPages)
            assertEquals("/api/fatawas/themes/priere/questions", urls[0].encodedPath)
            assertEquals("2", urls[0].parameters["page"])
            assertEquals("/api/fatawas/search", urls[1].encodedPath)
            assertEquals("100%", urls[1].parameters["q"])
        }

    @Test
    fun unknownQuestionIsAnErrorRatherThanAnEmptyBody() =
        runTest {
            assertFailsWith<ClientRequestException> {
                api(HttpStatusCode.NotFound) { """{"title":"Not Found"}""" to emptyMap() }.fetchWrittenFatwa(999)
            }
        }

    @Test
    fun pagingSourceReportsTheTotalStopsOnTheLastPageAndDropsRepeats() =
        runTest {
            val totals = mutableListOf<Int>()
            val client =
                api { url ->
                    when (url.parameters["page"]) {
                        "1" -> summaries(1, 2) to pageHeaders(total = 3, pages = 2)
                        else -> summaries(2, 3) to pageHeaders(total = 3, pages = 2)
                    }
                }
            val source = WrittenFatwaPagingSource({ client.fetchWrittenFatwaThemeQuestions("priere", it) }, totals::add)

            val first = source.load(PagingSource.LoadParams.Refresh(null, 20, false))
            assertIs<PagingSource.LoadResult.Page<Int, WrittenFatwaSummary>>(first)
            assertEquals(listOf(1, 2), first.data.map { it.id })
            assertEquals(2, first.nextKey)

            val second = source.load(PagingSource.LoadParams.Append(2, 20, false))
            assertIs<PagingSource.LoadResult.Page<Int, WrittenFatwaSummary>>(second)
            assertEquals(listOf(3), second.data.map { it.id })
            assertNull(second.nextKey)
            assertEquals(listOf(3, 3), totals)
        }
}
