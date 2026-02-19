package com.quilter.bookapplication.data.service

import com.quilter.bookapplication.data.repository.Constant.PAGE_SIZE
import com.quilter.bookapplication.data.service.model.BookDto
import io.reactivex.rxjava3.schedulers.Schedulers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import kotlin.jvm.java
import kotlin.text.contains
import kotlin.text.startsWith
import kotlin.text.trimIndent

class OpenLibraryApiTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var api: OpenLibraryApi

    @Before
    fun setup() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(okHttpClient)
            .addConverterFactory(NetworkConfig.json.asConverterFactory("application/json".toMediaType()))
            .addCallAdapterFactory(RxJava3CallAdapterFactory.createWithScheduler(Schedulers.trampoline()))
            .build()

        api = retrofit.create(OpenLibraryApi::class.java)
    }

    @After
    fun teardown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `API handles happy path appropriately`() {
        // given
        val jsonResponse = """
            {
              "key": "/subjects/programming",
              "name": "Programming",
              "subject_type": "subject",
              "work_count": 100,
              "works": [
                {
                  "key": "/works/OL123W",
                  "title": "Clean Code",
                  "edition_count": 10,
                  "authors": [
                    {
                      "key": "/authors/OL1A",
                      "name": "Robert Martin"
                    }
                  ],
                  "has_fulltext": true,
                  "cover_id": 12345,
                  "ia": "cleancode00mart"
                },
                {
                  "key": "/works/OL456W",
                  "title": "Design Patterns",
                  "edition_count": 5,
                  "authors": [
                    {
                      "key": "/authors/OL2A",
                      "name": "Gang of Four"
                    }
                  ],
                  "has_fulltext": false,
                  "cover_id": null
                }
              ]
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setBody(jsonResponse)
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
        )

        // when
        val result: BookDto = api.getSubjectBooks(
            subject = "programming",
            limit = PAGE_SIZE,
            offset = 24,
            details = true
        ).blockingGet()

        // then
        val request = mockWebServer.takeRequest()
        val requestPath = request.path ?: ""

        assertTrue(
            "Path should contain /subjects/programming.json",
            requestPath.startsWith("/subjects/programming.json")
        )
        assertTrue(
            "Query should contain limit=12",
            requestPath.contains("limit=12")
        )
        assertTrue(
            "Query should contain offset=24",
            requestPath.contains("offset=24")
        )
        assertTrue(
            "Query should contain details=true",
            requestPath.contains("details=true")
        )
        assertEquals("GET", request.method)

        // then
        assertEquals("/subjects/programming", result.key)
        assertEquals("Programming", result.name)
        assertEquals("subject", result.subjectType)
        assertEquals(100, result.workCount)
        assertEquals(2, result.works.size)

        val work1 = result.works[0]
        assertEquals("/works/OL123W", work1.key)
        assertEquals("Clean Code", work1.title)
        assertEquals(10, work1.editionCount)
        assertEquals(1, work1.authors.size)
        assertEquals("Robert Martin", work1.authors[0].name)
        assertEquals("/authors/OL1A", work1.authors[0].key)
        assertEquals(true, work1.hasFulltext)
        assertEquals(12345, work1.coverId)
        assertEquals("cleancode00mart", work1.internetArchiveId)

        val work2 = result.works[1]
        assertEquals("Design Patterns", work2.title)
        assertEquals(null, work2.coverId)
        assertEquals("Gang of Four", work2.authors[0].name)
    }

    @Test
    fun `API handles error responses appropriately`() {
        // given
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setBody("Not Found")
        )

        // when
        val testObserver = api.getSubjectBooks(
            subject = "nonexistent",
            limit = PAGE_SIZE,
            offset = 0,
            details = true
        ).test()

        // then
        testObserver.assertError { error ->
            error is HttpException && error.code() == 404
        }
    }

    @Test
    fun `API handles malformed JSON gracefully`() {
        // given
        val jsonWithExtraFields = """
            {
              "key": "/subjects/programming",
              "name": "Programming",
              "subject_type": "subject",
              "work_count": 1,
              "extra_field_we_dont_map": "should be ignored",
              "another_unknown_field": 12345,
              "works": [
                {
                  "key": "/works/OL123W",
                  "title": "Test Book",
                  "edition_count": 1,
                  "authors": [{"key": "/authors/OL1A", "name": "Test Author"}],
                  "has_fulltext": false,
                  "unknown_work_field": "ignored too"
                }
              ]
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setBody(jsonWithExtraFields)
                .setResponseCode(200)
        )

        // when
        val result = api.getSubjectBooks("programming", PAGE_SIZE, 0, true)
            .blockingGet()

        // then
        assertEquals("Programming", result.name)
        assertEquals(1, result.works.size)
        assertEquals("Test Book", result.works[0].title)
    }
}
