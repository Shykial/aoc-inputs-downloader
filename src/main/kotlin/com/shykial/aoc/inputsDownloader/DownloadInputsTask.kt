package com.shykial.aoc.inputsDownloader

import kotlinx.coroutines.runBlocking
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.nio.file.Path

@DisableCachingByDefault
public abstract class DownloadInputsTask : DefaultTask() {
    @get:Input
    public abstract val aocYear: Property<Int>

    @get:Input
    public abstract val daysInAoc: Property<Int>

    @get:Input
    public abstract val inputsDirectory: Property<Path>

    @get:Input
    @get:Option(option = "sessionCookie", description = "Session cookie")
    @get:Optional
    public abstract val sessionCookieParam: Property<String>

    @get:Input
    @get:Optional
    public abstract val sessionCookieProvider: Property<() -> String>

    @get:Input
    public abstract val fileNameMapping: Property<(Int) -> String>

    @TaskAction
    public fun downloadInputs() {
        val daysInAoc = daysInAoc.get()
        require(daysInAoc in 1..25) { "Invalid number of daysInAoc provided: $daysInAoc, should be within 1..25" }
        runBlocking {
            InputsDownloader.downloadAocInputs(
                inputDirectory = inputsDirectory.get(),
                sessionCookieProvider = sessionCookieParam.orNull?.let { { it } } ?: sessionCookieProvider.get(),
                fileNameMapping = fileNameMapping.get(),
                aocYear = aocYear.get(),
                daysInAoc = daysInAoc,
                logger = logger,
            )
        }
    }
}
