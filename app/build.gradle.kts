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

// Each published update needs a higher versionCode; versionName is what people see.
val schoolVersionCode: Int = readSchoolSettings()["versionCode"].let { code ->
    if (code == null) 1 else (code as? Int)?.takeIf { it > 0 }
        ?: throw GradleException("\"versionCode\" in school.json must be a whole number above 0, not $code")
}
val schoolVersionName = readSchoolSettings()["versionName"] as String? ?: "1.0"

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
        versionCode = schoolVersionCode
        versionName = schoolVersionName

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
        buildConfig = true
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

    /** A published app's ID can't be changed, and schools mustn't share one, so releases have to name theirs. */
    @get:Input
    abstract val requireApplicationId: Property<Boolean>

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
        if (requireApplicationId.get() && (settings["applicationId"] as String?).isNullOrBlank()) {
            throw GradleException(
                "Release builds need an \"applicationId\" in ${pack.resolve("school.json")}, such as " +
                    "com.yourschool.techniques. Choose carefully: it can't be changed once the app is published.",
            )
        }
        val name = settings["schoolName"] as String?
            ?: throw GradleException("school.json needs a \"schoolName\"")
        val iconColor = color("iconBackgroundColor", settings["iconBackgroundColor"]) ?: "#FFFFFF"

        val missing = (settings["categories"] as List<*>?).orEmpty()
            .flatMap { ((it as Map<*, *>)["images"] as Map<*, *>?)?.values.orEmpty() }
            .filterNot { pack.resolve("images/$it").isFile }
        if (missing.isNotEmpty()) throw GradleException("Missing from ${pack.resolve("images")}: $missing")

        files.sync {
            from(pack) { include("school.json", "videos/**", "images/**", "font.ttf", "font-bold.ttf") }
            into(assetsDir)
        }
        // The optional logos fall back to the main one.
        val logos = mapOf(
            "school_logo.png" to logo,
            "school_logo_mono.png" to pack.resolve("logo-mono.png").takeIf { it.isFile }.let { it ?: logo },
            "school_logo_header.png" to pack.resolve("logo-header.png").takeIf { it.isFile }.let { it ?: logo },
        )
        files.sync {
            logos.forEach { (resource, file) ->
                from(file) {
                    into("drawable-nodpi")
                    rename { resource }
                }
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
        writeLaunchColors(settings)
    }

    /** The color behind the launch screen, matching what the app will draw once it has started. */
    private fun writeLaunchColors(settings: Map<*, *>) {
        val darkColors = settings["darkColors"] as Map<*, *>?
        val light = color("backgroundColor", settings["backgroundColor"]) ?: DEFAULT_LIGHT_BACKGROUND
        val dark = color("darkColors.backgroundColor", darkColors?.get("backgroundColor")) ?: DEFAULT_DARK_BACKGROUND
        val appearance = settings["appearance"]
        writeLaunchColor("values", if (appearance == "dark") dark else light)
        writeLaunchColor("values-night", if (appearance == "light") light else dark)
    }

    private fun writeLaunchColor(folder: String, color: String) {
        val values = resDir.get().asFile.resolve(folder).apply { mkdirs() }
        values.resolve("school_launch.xml").writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <color name="school_window_background">$color</color>
            </resources>
            """.trimIndent(),
        )
    }

    private fun color(name: String, value: Any?): String? {
        val text = value as String? ?: return null
        if (!text.matches(Regex("#[0-9a-fA-F]{6}"))) {
            throw GradleException("\"$name\" must look like #1A2B3C, not $text")
        }
        return text
    }

    private companion object {
        /** The standard Material page colors, used when the school gives none. */
        const val DEFAULT_LIGHT_BACKGROUND = "#FEF7FF"
        const val DEFAULT_DARK_BACKGROUND = "#141218"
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
            requireApplicationId.set(variant.buildType == "release")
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
