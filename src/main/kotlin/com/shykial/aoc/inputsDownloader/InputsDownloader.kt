package com.shykial.aoc.inputsDownloader

import io.ktor.client.HttpClient
import io.ktor.client.engine.java.Java
import io.ktor.client.request.cookie
import io.ktor.client.request.get
import io.ktor.client.request.url
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.gradle.api.GradleException
import org.gradle.api.logging.Logger
import java.nio.file.Path
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.path.createDirectories
import kotlin.io.path.isDirectory
import kotlin.io.path.name
import kotlin.io.path.useDirectoryEntries
import kotlin.io.path.writeText

internal val AOC_ZONE_ID: ZoneId = ZoneOffset.ofHours(-5)

internal object InputsDownloader {
    private const val AOC_BASE_PATH = "https://adventofcode.com"
    private val httpClient = HttpClient(Java) {
        expectSuccess = true
    }

    suspend fun downloadAocInputs(
        inputDirectory: Path,
        aocYear: Int,
        daysInAoc: Int,
        fileNameMapping: (Int) -> String,
        sessionCookieProvider: () -> String,
        logger: Logger,
    ) {
        if (!inputDirectory.isDirectory()) inputDirectory.createDirectories()
        val lastDayOfAoc = ZonedDateTime.of(aocYear, 12, daysInAoc, 0, 0, 0, 0, AOC_ZONE_ID)
        val daysWithMissingInputs = getDaysWithMissingInputs(
            inputDirectory = inputDirectory,
            lastDayOfAoc = lastDayOfAoc,
            fileNameMapping = fileNameMapping,
            logger = logger,
        ).ifEmpty { return }
        downloadMissingInputs(
            aocYear = aocYear,
            inputDirectory = inputDirectory,
            daysToDownload = daysWithMissingInputs,
            sessionCookie = sessionCookieProvider(),
            fileNameMapping = fileNameMapping,
            logger = logger,
        )
    }

    private suspend fun downloadMissingInputs(
        aocYear: Int,
        inputDirectory: Path,
        daysToDownload: Collection<Int>,
        sessionCookie: String,
        fileNameMapping: (Int) -> String,
        logger: Logger,
    ) {
        val failuresPerDay = ConcurrentHashMap<Int, Throwable>()
        coroutineScope {
            logger.lifecycle("Downloading inputs for days $daysToDownload")
            val counter = AtomicInteger()
            daysToDownload.forEach { dayNumber ->
                launch {
                    try {
                        val downloadedInput = downloadDayInputAsString(
                            aocYear = aocYear,
                            dayNumber = dayNumber,
                            sessionCookie = sessionCookie,
                        )
                        inputDirectory
                            .resolve(fileNameMapping(dayNumber))
                            .writeText(downloadedInput)
                        logger.info("Downloaded input for day $dayNumber - ${counter.incrementAndGet()}/${daysToDownload.size}")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        failuresPerDay[dayNumber] = e
                        logger.error("Failed downloading input for day $dayNumber - ${e.message}")
                        logger.debug("Failure details for day $dayNumber", e)
                    }
                }
            }
        }
        if (failuresPerDay.isNotEmpty()) throw GradleException("Failed downloading inputs for days ${failuresPerDay.keys.sorted()}")
    }

    private fun getDaysWithMissingInputs(
        inputDirectory: Path,
        lastDayOfAoc: ZonedDateTime,
        fileNameMapping: (Int) -> String,
        logger: Logger,
    ): Collection<Int> {
        val now = ZonedDateTime.now(AOC_ZONE_ID)
        val firstDayOfAoc = lastDayOfAoc.withDayOfMonth(1)
        if (now < firstDayOfAoc) {
            logger.warn("Advent of Code ${lastDayOfAoc.year} hasn't started yet, nothing to download")
            return emptyList()
        }

        val availableDays = 1..minOf(now, lastDayOfAoc).dayOfMonth
        val availableDaysByFileName = availableDays.associateBy(fileNameMapping)
        val existingFilesNames = inputDirectory.useDirectoryEntries { entries ->
            entries.map { it.name }.toSet()
        }
        return (availableDaysByFileName - existingFilesNames).values
    }

    private suspend fun downloadDayInputAsString(
        aocYear: Int,
        dayNumber: Int,
        sessionCookie: String,
    ) = httpClient.get {
        url("$AOC_BASE_PATH/$aocYear/day/$dayNumber/input")
        cookie("session", sessionCookie)
    }.bodyAsText()
}
