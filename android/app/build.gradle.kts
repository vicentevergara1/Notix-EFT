import java.net.URI
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    jacoco
}
fun apiUrl(clave: String): String {
    val valor = providers.gradleProperty(clave).orNull?.trim().orEmpty()
    if (valor.isEmpty()) return ""
    val url = URI(valor)
    require(url.scheme in listOf("http", "https") && url.host != null &&
        url.userInfo == null && url.query == null && url.fragment == null
    ) { "$clave debe ser una URL HTTP o HTTPS sin credenciales, consulta ni fragmento." }
    return valor.trimEnd('/') + "/"
}

android {
    namespace = "com.duoc.notixnuevo"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.duoc.notixnuevo"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "USUARIOS_URL", "\"${apiUrl("notix.usuariosUrl")}\"")
        buildConfigField("String", "TRAMITES_URL", "\"${apiUrl("notix.tramitesUrl")}\"")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Firma release: usa variables de entorno privadas, nunca claves en Git.
    val keystore = providers.environmentVariable("NOTIX_KEYSTORE").orNull
    val storePass = providers.environmentVariable("NOTIX_STORE_PASSWORD").orNull
    val alias = providers.environmentVariable("NOTIX_KEY_ALIAS").orNull
    val keyPass = providers.environmentVariable("NOTIX_KEY_PASSWORD").orNull
    if (!keystore.isNullOrBlank() && !storePass.isNullOrBlank() &&
        !alias.isNullOrBlank() && !keyPass.isNullOrBlank()) {
        signingConfigs.create("notixRelease") {
            storeFile = file(keystore)
            storePassword = storePass
            keyAlias = alias
            keyPassword = keyPass
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("notixRelease")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.02.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0")
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.14.6")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}

tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    group = "verification"
    description = "Reporta cobertura de la logica Android (ViewModel, Repository y validaciones)"

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    val kotlinClasses = layout.buildDirectory.dir(
        "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
    )

    classDirectories.setFrom(
        fileTree(kotlinClasses) {
            include(
                "com/duoc/notixnuevo/data/NotixRepository*.class",
                "com/duoc/notixnuevo/viewmodel/NotixViewModel*.class",
                "com/duoc/notixnuevo/viewmodel/ReglasTramiteKt*.class"
            )
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory.dir("jacoco")) {
            include("*.exec")
        }
    )
}
