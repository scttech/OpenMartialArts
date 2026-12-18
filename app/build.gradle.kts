import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// The "school pack" is the folder holding school.json, logo.png, videos/ and optionally images/.
// A private school/ folder wins over the committed school-example/.
val schoolDir: Directory = rootProject.layout.projectDirectory.let { root ->
    root.dir("school").takeIf { it.file("school.json").asFile.exists() } ?: root.dir("school-example")
}

fun readSchoolSettings(): Map<*, *> {
    val json = providers.fileContents(schoolDir.file("school.json")).asText.get()
    return runCatching { JsonSlurper().parseText(json) as Map<*, *> }.getOrElse {
        throw GradleException("${schoolDir.file("school.json").asFile} is not valid JSON: ${it.message}")
    }
}

val schoolApplicationId = readSchoolSettings()["applicationId"] as String?

android {
    namespace = "com.scttech.android.kotlin.openmartialarts"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = schoolApplicationId ?: "com.scttech.android.kotlin.openmartialarts"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    lint {
        warningsAsErrors = true
        abortOnError = true
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

/** Turns a school pack into the app's assets (config, videos) and resources (name, logo, icon color). */
abstract class SchoolPackTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val packDir: DirectoryProperty

    @get:OutputDirectory
    abstract val assetsDir: DirectoryProperty

    @get:OutputDirectory
    abstract val resDir: DirectoryProperty

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun generate() {
        val pack = packDir.get().asFile
        val logo = pack.resolve("logo.png")
        if (!logo.isFile) throw GradleException("Missing logo: add a square PNG at $logo")
        val settings = JsonSlurper().parse(pack.resolve("school.json")) as Map<*, *>
        val name = settings["schoolName"] as String?
            ?: throw GradleException("school.json needs a \"schoolName\"")
        val iconColor = settings["iconBackgroundColor"] as String? ?: "#FFFFFF"
        if (!iconColor.matches(Regex("#[0-9a-fA-F]{6}"))) {
            throw GradleException("\"iconBackgroundColor\" must look like #1A2B3C, not $iconColor")
        }

        val missing = (settings["categories"] as List<*>?).orEmpty()
            .flatMap { ((it as Map<*, *>)["images"] as Map<*, *>?)?.values.orEmpty() }
            .filterNot { pack.resolve("images/$it").isFile }
        if (missing.isNotEmpty()) throw GradleException("Missing from ${pack.resolve("images")}: $missing")

        files.sync {
            from(pack) { include("school.json", "videos/**", "images/**") }
            into(assetsDir)
        }
        files.sync {
            from(logo) {
                into("drawable-nodpi")
                rename { "school_logo.png" }
            }
            into(resDir)
        }
        val values = resDir.get().asFile.resolve("values").apply { mkdirs() }
        values.resolve("school.xml").writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <string name="app_name">"${escape(name)}"</string>
                <color name="school_icon_background">$iconColor</color>
            </resources>
            """.trimIndent(),
        )
    }

    private fun escape(text: String) = text
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("&", "&amp;")
        .replace("<", "&lt;")
}

androidComponents {
    onVariants { variant ->
        val task = tasks.register<SchoolPackTask>("${variant.name}SchoolPack") {
            packDir.set(schoolDir)
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, SchoolPackTask::assetsDir)
        variant.sources.res?.addGeneratedSourceDirectory(task, SchoolPackTask::resDir)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
