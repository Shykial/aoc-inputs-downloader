package com.shykial.aoc.inputsDownloader

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.get
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import java.nio.file.Path
import java.time.Month
import java.time.ZonedDateTime

private const val DEFAULT_INPUTS_DIRECTORY_NAME = "inputs"
private const val DEFAULT_DAYS_IN_AOC = 25

public class InputsDownloaderPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val downloadInputsExtension = extensions.create<DownloadInputsExtension>("downloadAocInputs")
                .applyConventions(project)

            tasks.register<DownloadInputsTask>("downloadAocInputs") {
                applyFromExtension(downloadInputsExtension)
            }
        }
    }

    private fun DownloadInputsTask.applyFromExtension(downloadInputsExtension: DownloadInputsExtension) {
        aocYear.set(downloadInputsExtension.aocYear)
        daysInAoc.set(downloadInputsExtension.daysInAoc)
        inputsDirectory.set(downloadInputsExtension.inputsDirectory)
        fileNameMapping.set(downloadInputsExtension.fileNameMapping)
        sessionCookieProvider.set(downloadInputsExtension.sessionCookieProvider)
    }

    private fun DownloadInputsExtension.applyConventions(project: Project) = apply {
        aocYear.convention(project.provider { getCurrentAocYear() })
        daysInAoc.convention(DEFAULT_DAYS_IN_AOC)
        inputsDirectory.convention(project.provider { project.getDefaultInputsDirectory() })
        fileNameMapping.convention { it.toDefaultAocFileName() }
    }

    private fun getCurrentAocYear() = with(ZonedDateTime.now(AOC_ZONE_ID)) {
        when (month) {
            Month.DECEMBER -> year
            else -> year - 1
        }
    }

    private fun Project.getDefaultInputsDirectory(): Path = project.extensions.getByType<SourceSetContainer>()["main"]
        .resources
        .srcDirs
        .first()
        .resolve(DEFAULT_INPUTS_DIRECTORY_NAME)
        .toPath()

    private fun Int.toDefaultAocFileName() = "Day${this.toString().padStart(2, '0')}.txt"
}

public abstract class DownloadInputsExtension {
    public abstract val aocYear: Property<Int>
    public abstract val daysInAoc: Property<Int>
    public abstract val inputsDirectory: Property<Path>
    internal abstract val sessionCookieProvider: Property<() -> String>
    internal abstract val fileNameMapping: Property<(Int) -> String>

    public fun sessionCookie(block: () -> String) {
        sessionCookieProvider.set(block)
    }

    public fun fileNameMapping(block: (Int) -> String) {
        fileNameMapping.set(block)
    }
}
