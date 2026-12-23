import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.BOOLEAN
import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.buildkonfig)
}

val appNamespace: String = providers.gradleProperty("app.namespace").get()

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    android {
        namespace = "$appNamespace.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.koin.android)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonMain.dependencies {
            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.materialIconsCore)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)

            // Lifecycle / Navigation
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.androidx.savedstate.compose)
            implementation(libs.navigation3.ui)

            // KotlinX
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            // Network
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.serialization.kotlinxJson)

            // DI
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Storage
            implementation(libs.multiplatformSettings)
            implementation(libs.multiplatformSettings.noArg)
            implementation(libs.multiplatformSettings.coroutines)
            implementation(libs.ksafe)

            // Logging / Image / Permissions
            implementation(libs.kermit)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.moko.permissions.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.koin.test)
            implementation(libs.multiplatformSettings.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.turbine)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// ── 多語系 ────────────────────────────────────────────────────────────────
// 文字放在 src/commonMain/composeResources/values*/strings.xml，程式裡用 Res.string.xxx。
// values/ 是英文（也是找不到對應語系時的預設），values-zh/ 是繁中（簡中、港澳的使用者也會看到繁中）。
compose.resources {
    packageOfResClass = "$appNamespace.core.resources"
}

// 每個語系都要有跟 values/ 相同的 key；漏翻不會編譯失敗，只會默默顯示英文。
// 執行：./gradlew :shared:checkStringResources（已掛在 check 底下）
val checkStringResources = tasks.register("checkStringResources") {
    group = "verification"
    description = "Checks that every locale defines the same string keys as values/."
    val resourcesDir = layout.projectDirectory.dir("src/commonMain/composeResources")
    inputs.dir(resourcesDir)

    doLast {
        val keyRegex = Regex("""<(?:string|plurals|string-array)\s+name="([^"]+)"""")
        fun keysOf(dir: File): Set<String> = dir.listFiles { file -> file.extension == "xml" }.orEmpty()
            .flatMap { file -> keyRegex.findAll(file.readText()).map { it.groupValues[1] } }
            .toSet()

        val root = resourcesDir.asFile
        val expected = keysOf(root.resolve("values"))
        val problems = root.listFiles { dir -> dir.isDirectory && dir.name.startsWith("values-") }.orEmpty()
            .sortedBy { it.name }
            .flatMap { localeDir ->
                val actual = keysOf(localeDir)
                (expected - actual).sorted().map { "${localeDir.name} 缺少 $it" } +
                    (actual - expected).sorted().map { "${localeDir.name} 多出 $it（values/ 沒有）" }
            }

        if (problems.isNotEmpty()) {
            throw GradleException("多語系 key 不一致：\n" + problems.joinToString("\n") { "  $it" })
        }
    }
}

tasks.named("check") { dependsOn(checkStringResources) }

// ── 環境設定 ──────────────────────────────────────────────────────────────
// 在 common 程式碼用 AppBuildConfig.BASE_URL 等取用。
// 切換環境：-Pbuildkonfig.flavor=staging|prod（預設 dev），
// Xcode 建置無法帶 -P，可改在 local.properties 寫 buildkonfig.flavor=prod。
// 機密值讀自 secrets.properties（不進版控）；key 可加 flavor 前綴覆寫，例如 prod.BASE_URL。
val secrets = Properties().apply {
    rootProject.file("secrets.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

fun secret(key: String, flavor: String? = null, default: String = ""): String =
    flavor?.let { secrets.getProperty("$it.$key") } ?: secrets.getProperty(key, default)

buildkonfig {
    packageName = "$appNamespace.core.common"
    exposeObjectWithName = "AppBuildConfig"
    flavorPropertiesFile = rootProject.layout.projectDirectory.file("local.properties")

    defaultConfigs {
        buildConfigField(STRING, "ENVIRONMENT", "dev")
        buildConfigField(BOOLEAN, "IS_DEBUG", "true")
        buildConfigField(STRING, "BASE_URL", secret("BASE_URL", default = "https://example.com/"))
        buildConfigField(STRING, "API_KEY", secret("API_KEY"))
    }
    defaultConfigs("staging") {
        buildConfigField(STRING, "ENVIRONMENT", "staging")
        buildConfigField(BOOLEAN, "IS_DEBUG", "true")
        buildConfigField(STRING, "BASE_URL", secret("BASE_URL", "staging", "https://staging.example.com/"))
        buildConfigField(STRING, "API_KEY", secret("API_KEY", "staging"))
    }
    defaultConfigs("prod") {
        buildConfigField(STRING, "ENVIRONMENT", "prod")
        buildConfigField(BOOLEAN, "IS_DEBUG", "false")
        buildConfigField(STRING, "BASE_URL", secret("BASE_URL", "prod", "https://example.com/"))
        buildConfigField(STRING, "API_KEY", secret("API_KEY", "prod"))
    }
}

// ── Package 邊界檢查 ───────────────────────────────────────────────────────
// 單一模組沒有編譯期隔離，用這個檢查守住「之後能直接拆成多模組」的邊界：
//   core.*        只能 import core.*（不能依賴 feature 或 App 層的 di / navigation）
//   feature.<x>   只能 import core.* 與自己（feature 之間不互相依賴）
//                 且不能 import core.network、core.storage（資料一律經由 core.repository）
//   core.network / core.storage 不能 import core.repository（資料來源不依賴使用它的人）
//   其餘（App.kt、di、navigation）是組裝層，可以 import 全部
// 執行：./gradlew :shared:checkPackageBoundaries（已掛在 check 底下）
val checkPackageBoundaries = tasks.register("checkPackageBoundaries") {
    group = "verification"
    description = "Checks that core and feature packages respect the layering rules."
    val sourceDir = layout.projectDirectory.dir("src")
    val namespace = appNamespace
    inputs.dir(sourceDir)

    doLast {
        val rootPath = namespace.replace('.', '/')
        val importRegex = Regex("""^import\s+${Regex.escape(namespace)}\.([\w.]+)""")
        val violations = mutableListOf<String>()
        val featureForbidden = listOf("core.network.", "core.storage.")
        val dataSourceForbidden = listOf("core.repository.")

        sourceDir.asFileTree.matching { include("**/*.kt") }.forEach { file ->
            val relative = file.invariantSeparatorsPath.substringAfter("/kotlin/$rootPath/", "")
            val segments = relative.split('/')
            val layer = segments.firstOrNull()
            val allowedPrefixes = when (layer) {
                "core" -> listOf("core.")
                "feature" -> listOf("core.", "feature.${segments.getOrNull(1)}.")
                else -> return@forEach
            }
            val forbidden = when {
                // feature 只能透過 Repository 取資料，不能直接碰 HTTP client、token 或儲存
                layer == "feature" -> featureForbidden
                layer == "core" && segments.getOrNull(1) in setOf("network", "storage") -> dataSourceForbidden
                else -> emptyList()
            }
            file.useLines { lines ->
                lines.forEachIndexed { index, line ->
                    val imported = importRegex.find(line)?.groupValues?.get(1) ?: return@forEachIndexed
                    if (allowedPrefixes.none { imported.startsWith(it) } || forbidden.any { imported.startsWith(it) }) {
                        violations += "${file.name}:${index + 1}  ${line.trim()}"
                    }
                }
            }
        }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Package 邊界違規（feature 只能用 core 與自己，資料只能經由 core.repository；core.network / core.storage 不能用 core.repository）：\n" +
                    violations.joinToString("\n") { "  $it" }
            )
        }
    }
}

tasks.named("check") { dependsOn(checkPackageBoundaries) }
