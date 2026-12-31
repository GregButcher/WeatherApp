package weatherapp

import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import org.junit.runner.Description
import org.junit.runners.model.Statement
import weatherapp.core.Coordinates
import weatherapp.core.LocationPageState
import weatherapp.core.Place
import weatherapp.core.WeatherCore
import weatherapp.openmeteo.OpenMeteoForecastSource
import weatherapp.openmeteo.OpenMeteoPlaceSearch

/**
 * The app's one test seam: the real weather core against a fake web server returning recorded
 * Open-Meteo responses, at a time the test sets. Tests check the core's display-ready state.
 */
class WeatherCoreRule : ExternalResource() {
    val server = MockWebServer()
    /** The present time. Tests can move it while the app is open. */
    @Volatile
    var now: Instant = Instant.parse("2026-12-28T20:37:00Z")

    @Volatile
    var phoneTimeZone: ZoneId = ZoneOffset.UTC

    /** The present time as the phone shows it. */
    val nowOnPhone: LocalDateTime get() = LocalDateTime.ofInstant(now, phoneTimeZone)

    private val clock = object : Clock() {
        override fun instant() = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId) = throw UnsupportedOperationException()
    }

    val budapest = Place("Budapest", "Budapest", "Hungary", Coordinates(47.4979, 19.0402))
    val london = Place("London", "England", "United Kingdom", Coordinates(51.50853, -0.12574))
    val tokyo = Place("Tokyo", "Tokyo", "Japan", Coordinates(35.6895, 139.69171))

    private val files = TemporaryFolder()
    val savedLocationsFile by lazy { File(files.root, "saved-locations.json") }

    val forecastsFolder by lazy { File(files.root, "forecasts") }

    /** Gives up on a test that waits for something that never happens. */
    override fun apply(base: Statement, description: Description): Statement =
        Timeout.seconds(10).apply(super.apply(base, description), description)

    override fun before() {
        files.create()
        server.start()
    }

    override fun after() {
        server.close()
        files.delete()
    }

    /** Starts the app afresh. Whatever an earlier run stored is still there. */
    fun openApp() = WeatherCore(
        forecastSource = OpenMeteoForecastSource(clock, server.url("/")),
        placeSearch = OpenMeteoPlaceSearch(server.url("/")),
        savedLocationsFile = savedLocationsFile,
        forecastsFolder = forecastsFolder,
        clock = clock,
        phoneTimeZone = { phoneTimeZone },
    )

    /** The app last opened with [openAt]. */
    lateinit var core: WeatherCore
        private set

    /** The page [core] shows, which must have a forecast. */
    val page get() = core.showing

    /**
     * Opens the app for the first time and saves [place], with [response] as its forecast. The time zone comes
     * from the response, so it need not be the place's own.
     */
    fun openAt(place: Place, response: String): LocationPageState.Showing {
        savedLocationsFile.delete()
        forecastsFolder.deleteRecursively()
        core = openApp()
        respondWith(response)
        runBlocking { core.saveAndSelect(place) }
        return page
    }

    /** Closes the app and opens it again, without refreshing. */
    fun reopen() {
        core = openApp()
    }

    /** Refreshes [core] while the server fails. */
    fun refreshInVain() {
        respondWith("", code = 500)
        runBlocking { core.refresh() }
    }

    /** Puts a folder where the saved locations file belongs, so that writing it fails. */
    fun makeSavingFail() {
        savedLocationsFile.delete()
        File(savedLocationsFile, "in the way").mkdirs()
    }

    /** Puts a file where the forecasts folder belongs, so that writing to it fails. */
    fun makeStoringForecastsFail() {
        forecastsFolder.deleteRecursively()
        forecastsFolder.writeText("in the way")
    }

    fun respondWith(body: String, code: Int = 200) =
        server.enqueue(MockResponse(code = code, body = body))

    /** A response that arrives after any the server gives at once. */
    fun late(body: String, code: Int = 200, delayMillis: Long = 500): MockResponse = MockResponse.Builder()
        .code(code)
        .body(body)
        .headersDelay(delayMillis, TimeUnit.MILLISECONDS)
        .build()

    /** Answers by request, for tests where requests overlap. */
    fun respondBy(answer: (RecordedRequest) -> MockResponse) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = answer(request)
        }
    }

    fun recorded(name: String): String =
        checkNotNull(javaClass.getResource("/open-meteo/$name.json")).readText()
}

/** The selected location's page, which must have a forecast. */
val WeatherCore.showing get() = selectedPage as LocationPageState.Showing

/** The selected location's page, or null when there are no saved locations. */
val WeatherCore.selectedPage: LocationPageState?
    get() = savedLocations.value.selected?.page
