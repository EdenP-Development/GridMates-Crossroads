import java.security.MessageDigest
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import java.net.URI
import java.awt.RenderingHints
import java.awt.Color
import java.util.ArrayDeque
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

// V2-04B: selective, checksum-pinned QA scenery. Public release assets unchanged.
val brooksideV2Assets = layout.buildDirectory.dir("generated/brooksideV2/assets")
val v2Intake = rootProject.file("design/art/imports/v2")
val prepareBrooksideV2 = tasks.register("prepareBrooksideV2") {
    inputs.files(v2Intake.resolve("vegetation.zip"), v2Intake.resolve("ground-obstacles.zip"),
        fileTree(v2Intake.resolve("structures-travelers")) { include("part-*.bin") },
        fileTree(v2Intake.resolve("essential-ui")) { include("part-*.bin") })
    outputs.dir(brooksideV2Assets)
    doLast {
        val target = brooksideV2Assets.get().dir("art/v2/brookside").asFile
        target.mkdirs()
        fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
        fun extract(data: ByteArray, checksum: String, pins: Map<String, String>,
                    dimensions: Map<String, Pair<Int, Int>> = emptyMap()) {
            check(hash(data) == checksum) { "V2 source archive fingerprint" }
            val found = mutableSetOf<String>()
            ZipInputStream(data.inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val expected = pins[entry.name]
                    if (expected != null) {
                        check(found.add(entry.name))
                        val raw = zip.readBytes()
                        check(hash(raw) == expected) { "V2 sprite fingerprint: ${entry.name}" }
                        val decoded = requireNotNull(ImageIO.read(raw.inputStream()))
                        val (width, height) = dimensions[entry.name] ?: (512 to 512)
                        check(decoded.width == width && decoded.height == height && decoded.colorModel.hasAlpha())
                        target.resolve(entry.name).writeBytes(raw)
                    }
                    zip.closeEntry()
                }
            }
            check(found == pins.keys) { "Missing V2 sprites" }
        }
        extract(v2Intake.resolve("vegetation.zip").readBytes(),
            "691d8a6fed71209ea31ce61bc48cf0f3b5d92b5bb90c7296775488ed8275f551", mapOf(
                "oak.png" to "523bcb8e7cecaaaf13cdc278c72ef11d7852f6e598264f0d8e6b74281a4c07fa",
                "pine.png" to "a70291e51ca70e482d2d88fdffc06c0f8ff96c6422cbb67d386aa52582c667cb",
                "leafy_shrub.png" to "8e6522a312b8737de1774bef6c2b64eb176dc7399121d33526707accb4794566",
                "berry_bush.png" to "8a2e88485807e32583e7c866c48c5b4de003706779f4adb0717d43ee50bc0dd6"))
        extract(v2Intake.resolve("ground-obstacles.zip").readBytes(),
            "e8859b02ec8ca7df218909c831b0cc72ceeed10750823cdf02e112244b3cf92f", mapOf(
                "grass_tuft.png" to "24f96a8a8c32996664fe25022bca6077e3002345fd270aeb7dc9b51ee6f11285",
                "white_wildflowers.png" to "33d7b0de6a778a2c8179187ac4020400e6fbc88d1396e2cff3df1ec534f95c05",
                "yellow_wildflowers.png" to "e20d5a0bccc86c7521ef5c341e842c388294d4170487ae74963f0fd6732e8edb",
                "moss_boulder.png" to "6b128044f3ab8221d9e979da2f3c4efe39472329955b1d323fb08912d6c6e645"))
        val structures = ByteArrayOutputStream()
        for (i in 0 until 10) structures.write(v2Intake.resolve("structures-travelers/part-%02d.bin".format(i)).readBytes())
        extract(structures.toByteArray(),
            "dc6ff2fb6a998b8c426bd3e8d3ef4433fece6a67b46229403372259e1eae4d2b", mapOf(
                "cottage.png" to "2c14885e96928c46e3b131cde62ce115a4917a6d7abe0eb58cc183671c252137",
                "watermill.png" to "cbc92ac743a511b5953452e306e934f196f92882adcd000f8445f34726885966",
                "inn.png" to "e705437f52fc05cbcf362c5453cda2c41fee63d5e9da377464dcb71ef76968c0",
                "traveler_fox.png" to "f6db6b2c5489be84a7802a09e7fa09df7706fdfdcd26af1e70921a0ac8e590d3",
                "traveler_owl.png" to "565e7e00b600562410b13f1b97a5297706a4646734292995a2abea8f0f3d8e2b",
                "traveler_rabbit.png" to "d5a4870383bc6b1d247107863bf5613bc452dd9c0a5094925489b7616ad18837",
                "traveler_badger.png" to "b2eaa886ab6c9ed029db243f04c15ca62d514c890161416f453b226abaad1d7a"))
        val ui = ByteArrayOutputStream()
        for (i in 0 until 20) ui.write(v2Intake.resolve("essential-ui/part-%02d.bin".format(i)).readBytes())
        extract(ui.toByteArray(),
            "e65d81a4cadeb32d54c4c85b2d344129b5f50582bb126a8766d5f1d14d0241a7", mapOf(
                "die_1.png" to "9b6323262a1ea2924fef63151ea438ed7674f11463c68848bbc18f8daf29a04a",
                "die_2.png" to "67756f880a3bc16d1e7f1323dc7782066c39fb8e6927439bf37a84ced21dd9d8",
                "die_3.png" to "7db26875cf441dfbcb83a8284ec3263a264fab5f45bcc2976d8f5b47ca8c4734",
                "die_4.png" to "c10151235d2dabfe6e1ab2d4ef8d58e65aa34acdb9fac9cdea7f5f6700df7396",
                "die_5.png" to "543df264072287247d329d53b32c2a7fbfdc2d4ac5211f5221308522ae6591ed",
                "die_6.png" to "c01ad8a3db3449b4deb45882c1206b22a2eb6eba54034f21f393ffb77d248c23",
                "nav_home.png" to "910d9cd7e4aaa55b7a93a1d32c3a3404663bcbea932d1010b7a0e6be41c5aeeb",
                "nav_settings.png" to "537c1458f0a00304dc53fa0e16edd12fee14fb92f2deca90875659738e873951",
                "nav_journal.png" to "c1d84245749053d82dc53a8bb9dc464732c7903205a4da57925344b3f496edb6",
                "nav_map.png" to "b6d9404b930b9e32dc23a1e2d416705526c4819b74e229683aed0b98082a6a85"),
            dimensions = mapOf(
                "die_1.png" to (518 to 513),
                "die_2.png" to (518 to 512),
                "die_3.png" to (518 to 510),
                "die_4.png" to (514 to 518),
                "die_5.png" to (518 to 518),
                "die_6.png" to (518 to 518),
                "nav_home.png" to (518 to 419),
                "nav_settings.png" to (464 to 429),
                "nav_journal.png" to (518 to 419),
                "nav_map.png" to (484 to 422)))
    }
}

val requestedQaVersion = providers.gradleProperty("crossroadsQaVersionCode").orNull?.toIntOrNull()
if (providers.gradleProperty("crossroadsQaVersionCode").isPresent) {
    require(requestedQaVersion != null && requestedQaVersion in 2..2_100_000_000) { "Invalid QA versionCode" }
}
// Pinned, checksum-verified build-time import. Installed games never fetch branding.
val startupAssetsDir = layout.buildDirectory.dir("generated/startupBranding/assets")
val prepareStartupBranding = tasks.register("prepareStartupBranding") {
    val pins = listOf(
        Triple("spudacus.png", "015645bffb612e0f4311ec5a2d29e9c8bad91289/branding/spudacus/v1.0/full-transparent.png", "74773dbda822161f73a639f959e8bce5c6e0b333a94ebeb8ee27f620d4995d25"),
        Triple("gridmates.png", "9affedc94ca5a6b896d36148f46f14a4e8218c3a/branding/gridmates/v1.0/runtime-transparent.png", "eef6d631cac0b9523f7e0dbebac229f9a2458d36fe2e73e111d251704d9ff292")
    )
    inputs.property("startupPins", pins.toString())
    outputs.dir(startupAssetsDir)
    doLast {
        val folder = startupAssetsDir.get().dir("branding/startup/v1").asFile
        folder.mkdirs()
        fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
        for ((name, source, expected) in pins) {
            val dest = folder.resolve(name)
            if (!dest.isFile || hash(dest.readBytes()) != expected) {
                val url = URI("https://raw.githubusercontent.com/EdenP-Development/Eden-Development-Standards/" + source).toURL()
                val connection = url.openConnection().apply { connectTimeout = 15000; readTimeout = 30000 }
                val bytes = connection.getInputStream().use { it.readBytes() }
                check(hash(bytes) == expected) { "Startup branding checksum mismatch: " + name }
                dest.writeBytes(bytes)
            }
            check(hash(dest.readBytes()) == expected) { "Startup branding checksum mismatch: " + name }
        }
    }
}
 // BRANDING-115: preserve the exact master; generate a mask-safe adaptive foreground.
val launcherMaster = rootProject.file("design/art/imports/Crossroads-approved-icon-v1.png")
val launcherResDir = layout.buildDirectory.dir("generated/crossroadsLauncher/res")
val prepareCrossroadsLauncher = tasks.register("prepareCrossroadsLauncher") {
    inputs.file(launcherMaster)
    outputs.dir(launcherResDir)
    doLast {
        val bytes = launcherMaster.readBytes()
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        check(hash == "711cde86e7d7da605206b3c531ee80ba0d768860ab5f528ec836388555208d4b") { "Crossroads launcher master checksum mismatch" }
        val source = requireNotNull(ImageIO.read(launcherMaster))
        check(source.width == 1254 && source.height == 1254)
        // Remove only near-black pixels connected to the outer canvas edge.
        // Interior outlines and the approved original remain untouched.
        val w = source.width
        val h = source.height
        val cleaned = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        cleaned.setRGB(0, 0, w, h, source.getRGB(0, 0, w, h, null, 0, w), 0, w)
        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()
        fun offer(x: Int, y: Int) {
            if (x !in 0 until w || y !in 0 until h) return
            val i = y * w + x
            if (visited[i]) return
            visited[i] = true
            val c = Color(source.getRGB(x, y))
            if (maxOf(c.red, c.green, c.blue) <= 48) queue.addLast(i)
        }
        for (x in 0 until w) { offer(x, 0); offer(x, h - 1) }
        for (y in 0 until h) { offer(0, y); offer(w - 1, y) }
        var removed = 0
        while (queue.isNotEmpty()) {
            val i = queue.removeFirst()
            val x = i % w
            val y = i / w
            cleaned.setRGB(x, y, 0)
            removed++
            offer(x - 1, y); offer(x + 1, y); offer(x, y - 1); offer(x, y + 1)
        }
        check(removed > 0 && removed < w * h / 4) { "Unexpected launcher corner removal: $removed" }
        // GridMates launcher standard v1.0: Sudoku's 58 dp artwork on a 108 dp layer.
        // Eden-Development-Standards@9821e84330057c7744ff0f84ae3e85d380445c57
        val layer = BufferedImage(432, 432, BufferedImage.TYPE_INT_ARGB)
        val graphics = layer.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            graphics.drawImage(cleaned, 100, 100, 232, 232, null)
        } finally { graphics.dispose() }
        val output = launcherResDir.get().file("drawable-nodpi/ic_crossroads_family_foreground.png").asFile
        output.parentFile.mkdirs()
        check(ImageIO.write(layer, "png", output))
    }
}

// Private soundtrack input: explicit opt-in for owner builds, mandatory for release.
val soundtrackZip = providers.gradleProperty("crossroadsSoundtrackZip")
val soundtrackAssets = layout.buildDirectory.dir("generated/tabletopSoundtrack/assets")
val soundtrackPins = mapOf(
    "tabletop_01.m4a" to "4f5d43e6d0c23532e64450abab101419641dd7c75c4c1a74eb21b96e878b275d",
    "tabletop_02.m4a" to "00e78e47b362419e7bba0abc9757976acac62f12bd69db6f7ae7e9db4a331957",
    "tabletop_03.m4a" to "2f31914d2ec512fb957cce1ab9d3a66f0dec232c4327242a35959ece195abd21",
    "tabletop_04.m4a" to "8a8926d7288879588ac86a4e62c3f0c0876531aab66e51e73ddb00e98bab47a7",
    "tabletop_05.m4a" to "8c12b363aed8ef0376c841e556f9844a2c1d080242ae11974b3d39bd38db5eec",
    "tabletop_06.m4a" to "ba3431e8329d321173b32b35335c8add59e8ce8509f83579383c45970b7902b2"
)
val prepareTabletopSoundtrack = tasks.register("prepareTabletopSoundtrack") {
    inputs.property("pins", soundtrackPins)
    // Gradle requires a present file-collection provider even when no archive is supplied.
    inputs.files(soundtrackZip.map { listOf(rootProject.file(it)) }.orElse(emptyList<java.io.File>()))
    inputs.property("archiveProvided", soundtrackZip.isPresent)
    outputs.dir(soundtrackAssets)
    doLast {
        val output = soundtrackAssets.get().asFile
        output.deleteRecursively()
        output.mkdirs()
        val archive = soundtrackZip.orNull ?: return@doLast
        fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
        val bytes = rootProject.file(archive).readBytes()
        check(hash(bytes) == "e8f5c886cedb81881d23a4a8075ed33aa803ff9be77ffa2d58bc276099875fcd") {
            "Tabletop soundtrack archive checksum mismatch"
        }
        val verified = mutableMapOf<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val pin = soundtrackPins[entry.name]
                if (pin != null) {
                    check(!entry.isDirectory && entry.name !in verified)
                    val track = zip.readBytes()
                    check(hash(track) == pin) { "Soundtrack checksum mismatch: " + entry.name }
                    verified[entry.name] = track
                }
                zip.closeEntry()
            }
        }
        check(verified.keys == soundtrackPins.keys) { "Incomplete soundtrack archive" }
        val folder = output.resolve("soundtrack").apply { mkdirs() }
        verified.forEach { (name, track) -> folder.resolve(name).writeBytes(track) }
    }
}
val sourceValidationOnly = providers.gradleProperty("crossroadsSourceValidationOnly").map { it == "true" }.orElse(false)
val requireReleaseSoundtrack = tasks.register("requireReleaseSoundtrack") {
    dependsOn(prepareTabletopSoundtrack)
    doLast {
        check(soundtrackZip.isPresent || sourceValidationOnly.get()) { "Release requires the private verified soundtrack archive" }
        check(!(soundtrackZip.isPresent && sourceValidationOnly.get())) { "Source validation must not import private soundtrack assets" }
    }
}

// Preserve upstream legal files by component, including files inside AAR jars.
// This is evidence collection, not an assertion that every license is satisfied.
val thirdPartyAssets = layout.buildDirectory.dir("generated/thirdPartyNotices/assets")
val releaseRuntime = providers.provider { configurations.getByName("releaseRuntimeClasspath") }
val collectThirdPartyNotices = tasks.register("collectThirdPartyNotices") {
    inputs.files(releaseRuntime)
    outputs.dir(thirdPartyAssets)
    doLast {
        val root = thirdPartyAssets.get().dir("third-party-notices").asFile
        root.deleteRecursively()
        root.mkdirs()
        val inventory = mutableListOf<String>()
        val legalName = Regex("(?i)(LICENSE|LICENCE|NOTICE|COPYING|COPYRIGHT|AL2\\.0|LGPL2\\.1|DEPENDENCIES)([._-].*)?")
        fun extract(bytes: ByteArray, folder: java.io.File, depth: Int): Int {
            var count = 0
            ZipInputStream(bytes.inputStream()).use { zip ->
                var index = 0
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name.substringAfterLast('/')
                    if (!entry.isDirectory && legalName.matches(name)) {
                        folder.mkdirs()
                        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                        folder.resolve("${index}_$safe").writeBytes(zip.readBytes())
                        count++
                    } else if (!entry.isDirectory && depth == 0 && name.endsWith(".jar")) {
                        count += extract(zip.readBytes(), folder.resolve("jar_${index}"), depth + 1)
                    }
                    index++
                    zip.closeEntry()
                }
            }
            return count
        }
        releaseRuntime.get().incoming.artifacts.artifacts
            .sortedBy { it.id.componentIdentifier.displayName + ":" + it.file.name }
            .forEachIndexed { index, artifact ->
                val id = artifact.id.componentIdentifier
                if (id is org.gradle.api.artifacts.component.ModuleComponentIdentifier) {
                    val coordinate = "${id.group}:${id.module}:${id.version}"
                    val folder = root.resolve("${index}_" + coordinate.replace(Regex("[^A-Za-z0-9._-]"), "_"))
                    val count = if (artifact.file.extension in listOf("jar", "aar", "zip"))
                        extract(artifact.file.readBytes(), folder, 0) else 0
                    inventory.add("$coordinate | ${artifact.file.name} | embedded legal files: $count")
                }
            }
        root.resolve("inventory.txt").writeText(inventory.joinToString("\n", postfix = "\n"))
        root.resolve("README.txt").writeText(
            "Third-party components and original embedded legal files. " +
                "An entry with zero files requires separate upstream license/notice review.\n"
        )
        check(inventory.isNotEmpty()) { "No release runtime artifacts inventoried" }
    }
}

android {
    namespace = "com.playereden.gridmates.crossroads"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.playereden.gridmates.crossroads"
        minSdk = 26
        targetSdk = 35
        versionCode = requestedQaVersion ?: 1
        versionName = "0.1.0"
        // Public-facing label by default. The .qa build overrides it below.
        // This does NOT configure or authorize a production-signed release.
        resValue("string", "app_name", "Crossroads")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        // Deliberately PUBLIC QA-only identity, pinned to the sibling Word Search test signer.
        // DO NOT use this public key for production/public releases.
        create("qaPublicTestOnly") {
            storeFile = rootProject.file("qa-signing/wordsearch-qa.p12")
            storeType = "pkcs12"
            storePassword = "android"
            keyAlias = "wordsearchQa"
            keyPassword = "android"
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa"
            resValue("string", "app_name", "Crossroads QA")
            signingConfig = signingConfigs.getByName("qaPublicTestOnly")
        }
        getByName("release") {
            isMinifyEnabled = false
            // Production signing is NOT yet configured. Do not distribute release APKs.
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    sourceSets.getByName("main").assets.srcDir(rootProject.file("data"))
    sourceSets.getByName("main").assets.srcDir(startupAssetsDir)
    sourceSets.getByName("main").assets.srcDir(soundtrackAssets)
    sourceSets.getByName("release").assets.srcDir(thirdPartyAssets)
    androidResources { noCompress += "m4a" }
    sourceSets.getByName("main").res.srcDir(launcherResDir)
    // QA-only prototype assets; not bundled into the public release.
    sourceSets.getByName("debug").assets.srcDir(rootProject.file("design/prototypes"))
    sourceSets.getByName("debug").assets.srcDir(brooksideV2Assets)
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
tasks.named("preBuild").configure { dependsOn(prepareStartupBranding, prepareCrossroadsLauncher, prepareTabletopSoundtrack) }
tasks.matching { it.name == "preDebugBuild" }.configureEach { dependsOn(prepareBrooksideV2) }
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(requireReleaseSoundtrack, collectThirdPartyNotices) }
dependencies {
    implementation(project(":core"))
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
