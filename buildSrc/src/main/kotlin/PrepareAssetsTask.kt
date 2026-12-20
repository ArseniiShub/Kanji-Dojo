import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File

private fun String.capitalized(): String = replaceFirstChar { it.uppercase() }


fun Project.registerPrepareAppAssetTasks(androidOnly: Boolean = false) {
    // Android-only iteration builds skip the jvm asset prep along with the
    // jvm target itself (core/build.gradle.kts + settings.gradle.kts).
    val sourceSets = PrepareAssetsTask.SourceSet.values()
        .filter { !androidOnly || it != PrepareAssetsTask.SourceSet.Jvm }
    registerDictAssetGeneration()
    sourceSets.forEach { registerAppAssetTask(it) }
}

// Regenerates the dictionary asset (+ its SHA-256 sidecar) from data/dict/ so
// the manual build_asset.py step disappears from the workflow. Up-to-date when
// neither the dictionary text nor the version constant changed.
private fun Project.registerDictAssetGeneration() {
    val filesDir = file("src/commonMain/composeResources/files")
    val assetFile = File(filesDir, AppAssets.AppDataAssetFileName)
    val hashFile = File(filesDir, AppAssets.AppDataAssetHashFileName)
    val dictDir = rootProject.file("data/dict")
    val appAssetsKt = rootProject.file("buildSrc/src/main/kotlin/AppAssets.kt")
    val buildScript = rootProject.file("scripts/build_asset.py").absolutePath
    val assetPath = assetFile.absolutePath
    tasks.register("generateDictAsset", Exec::class.java) {
        description = "Regenerates the dictionary asset and its hash sidecar from data/dict/"
        group = "kanji dojo"
        inputs.dir(dictDir)
        inputs.file(appAssetsKt)
        inputs.file(buildScript)
        outputs.file(assetFile)
        outputs.file(hashFile)
        commandLine("/usr/bin/python3", buildScript, assetPath)
    }
}

private fun Project.registerAppAssetTask(sourceSet: PrepareAssetsTask.SourceSet) {
    val cleanupTask = tasks.findByName(CleanupLegacyAppAssetsTask.name)
        ?: tasks.create(CleanupLegacyAppAssetsTask.name, CleanupLegacyAppAssetsTask::class.java)

    val composeResourcesDir = File(project.rootDir, "core/src/${sourceSet.title}/composeResources")
    val assetsDir = File(composeResourcesDir, "files")

    val prepareTask = tasks.create(
        "prepareKanjiDojoAssetsFor${sourceSet.title.capitalized()}",
        PrepareAssetsTask::class.java,
        {
            this.sourceSet = sourceSet
            this.assetsPath = assetsDir.path
        }
    )

    prepareTask.dependsOn(cleanupTask)
    // The common asset dir holds the generated dictionary; produce it before
    // the prune step runs so the fresh asset/sidecar survive.
    if (sourceSet == PrepareAssetsTask.SourceSet.Common) {
        prepareTask.dependsOn("generateDictAsset")
    }

    val sourceSetTitle = "${sourceSet.title.capitalized()}"
    val dependentTasks = setOf(
        "copyNonXmlValueResourcesFor$sourceSetTitle",
        "prepareComposeResourcesTaskFor${sourceSetTitle}"
    )

    dependentTasks
        .map { tasks.findByName(it) ?: throw IllegalStateException("Task $it not found") }
        .forEach {
            println("Setting up dependency for ${it.name}")
            it.dependsOn(prepareTask)
            it.mustRunAfter(prepareTask)
        }

}

open class PrepareAssetsTask : DefaultTask() {

    enum class SourceSet(val assetLocation: AssetLocation) {

        Common(AppAssets.CommonAssetsLocation),
        Android(AppAssets.AndroidAssetsLocation),
        Jvm(AppAssets.DesktopAssetsLocation);

        val title: String = "${name.lowercase()}Main"

    }

    @Input
    lateinit var sourceSet: SourceSet

    @Input
    lateinit var assetsPath: String

    @get:OutputDirectory
    val output
        get() = assetsPath

    @TaskAction
    fun run() {
        println("Preparing Kanji Dojo Assets for $sourceSet at $assetsPath...")
        handleAssets(sourceSet.assetLocation)
    }

    private fun handleAssets(assetLocation: AssetLocation) {
        val assetsDir = File(assetsPath)
        if (!assetsDir.exists()) assetsDir.mkdirs()

        val expectedFileNames = assetLocation.expectedAssets.map { it.fileName }.toSet()
        val unexpectedFiles = assetsDir.listFiles()!!
            .filter { !expectedFileNames.contains(it.name) }

        if (unexpectedFiles.isNotEmpty()) {
            val unexpectedFileNames = unexpectedFiles.joinToString { it.name }
            println("Found ${unexpectedFiles.size} unknown assets [$unexpectedFileNames], removing...")

            unexpectedFiles.forEach { it.delete() }
        }

        assetLocation.expectedAssets.forEach { (fileName, url) ->
            url ?: return@forEach
            val assetFile = File(assetsDir, fileName)
            if (!assetFile.exists()) {
                println("Asset $fileName not found, downloading")
                downloadFile(assetFile, url)
            } else {
                println("Skipping $fileName downloading, already exist")
            }
        }
    }

    private fun downloadFile(file: File, url: String) {
        ant.invokeMethod("get", mapOf("src" to url, "dest" to file))
    }

}