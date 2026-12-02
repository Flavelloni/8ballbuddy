import com.varabyte.kobweb.gradle.application.util.configAsKobwebApplication
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.HexFormat
import javax.xml.parsers.DocumentBuilderFactory
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kobweb.application)
}

group = "org.example.eighballpatterns"
version = "1.0-SNAPSHOT"

// Firebase 13's npm packages require Node 24.12 or newer.
rootProject.allprojects {
    plugins.withType<NodeJsPlugin> {
        project.extensions.configure<NodeJsEnvSpec> { version.set("24.13.0") }
    }
}

val generatedShotResources = layout.buildDirectory.dir("generated/shotResources")
val rawShotResources = layout.projectDirectory.dir("src/jsMain/resources/public/8ball")

val generateEightBallManifest = tasks.register("generateEightBallManifest") {
    val shotsDir = rawShotResources
    val publicationRoot = generatedShotResources
    inputs.files(fileTree(shotsDir) {
        include("**/meta.json", "**/layout.jpg", "**/clip.mp4", "**/source-info.json")
        exclude("**/*_bad/**", "**/.*/**")
    })
    outputs.dir(publicationRoot)

    doLast {
        val root = shotsDir.asFile
        val outputRoot = publicationRoot.get().asFile.resolve("public/8ball")
        val idPattern = Regex("[A-Za-z0-9_-]{11}/[0-9]{6}(?:_[0-9]+)?")
        // Preflight the entire collection before replacing any generated publication files.
        val plans = root.walkTopDown()
            .onEnter { !it.name.startsWith(".") && !it.name.endsWith("_bad") }
            .filter { it.isDirectory && it.resolve("meta.json").isFile }
            .map { shotDir ->
                require(listOf("layout.jpg", "clip.mp4").all { shotDir.resolve(it).isFile }) {
                    "Annotated shot is missing layout.jpg or clip.mp4: $shotDir"
                }
                val path = shotDir.relativeTo(root).invariantSeparatorsPath
                val parts = path.split('/')
                @Suppress("UNCHECKED_CAST")
                val meta = (JsonSlurper().parse(shotDir.resolve("meta.json")) as Map<String, Any?>).toMutableMap()
                require(meta["discipline"] == 9 || meta["isBreak"] == true || !(meta.containsKey("ball") && meta["ball"] == null)) {
                    "Non-break ball:null shots must be removed from the website: $path"
                }
                require(meta["discipline"] == null || meta["discipline"] in listOf(8,9)) { "Invalid discipline: $path" }
                if (meta["discipline"] == 9) {
                    require(meta["quarter"] is Number && (meta["quarter"] as Number).toDouble() in listOf(1.0,2.0,3.0,4.0)) { "Annotate the cue ball quarter before publishing: $path" }
                    val table=meta["tableSelection"] as? Map<*, *> ?: error("Missing table corners: $path")
                    val image=javax.imageio.ImageIO.read(shotDir.resolve("layout.jpg")) ?: error("Invalid layout image: $path")
                    require(table["imageWidth"] == image.width && table["imageHeight"] == image.height) { "Table annotation dimensions differ from layout image: $path" }
                    val corners=table["corners"] as? List<*> ?: error("Missing table corners: $path")
                    require(table["schemaVersion"] == 1 && corners.size == 4) { "Invalid table annotation: $path" }
                    val points=corners.map { corner ->
                        val p=corner as? Map<*, *> ?: error("Invalid corner: $path")
                        val x=(p["x"] as? Number)?.toDouble() ?: error("Invalid corner: $path")
                        val y=(p["y"] as? Number)?.toDouble() ?: error("Invalid corner: $path")
                        require(x.isFinite() && y.isFinite() && x in 0.0..1.0 && y in 0.0..1.0) { "Invalid corner: $path" }
                        x to y
                    }
                    for (i in 0..3) {
                        val a=points[i]; val b=points[(i+1)%4]; val c=points[(i+2)%4]
                        require((b.first-a.first)*(c.second-b.second)-(b.second-a.second)*(c.first-b.first) > .0001) { "Invalid table corner order: $path" }
                    }
                    require(points[0].second+points[1].second < points[2].second+points[3].second && points[0].first+points[3].first < points[1].first+points[2].first) { "Invalid table corner order: $path" }
                }
                ((meta["tableSelection"] ?: meta["ballSelection"] ?: meta["target"]) as? Map<*, *>)?.let { target ->
                    val hash = MessageDigest.getInstance("SHA-256").digest(shotDir.resolve("layout.jpg").readBytes())
                    require(target["imageSha256"] == HexFormat.of().formatHex(hash)) {
                        "Annotation belongs to a different crop/image. Re-annotate: $path"
                    }
                }
                val id = meta["id"] as? String ?: if (parts.size == 4) "${parts[1]}/${parts[3]}" else path
                require(idPattern.matches(id)) { "Invalid shot ID/folder structure: $path" }
                var ancestor: File? = shotDir.parentFile
                while (ancestor != null && ancestor != root.parentFile) {
                    val credits = ancestor.resolve("source-info.json")
                    if (credits.isFile) {
                        val info = JsonSlurper().parse(credits) as Map<*, *>
                        for (field in listOf("source", "videoLink", "ballColors", "browseOrder", "matchYear")) {
                            val missing = meta[field] == null || (meta[field] is String && (meta[field] as String).isBlank())
                            if (missing && info.containsKey(field)) meta[field] = info[field]
                        }
                        break
                    }
                    ancestor = ancestor.parentFile
                }
                val legacy = meta["legacyAssetPath"] as? String
                require(legacy == null || idPattern.matches(legacy)) { "Invalid legacy asset path: $legacy" }
                meta["id"] = id
                Triple(path, id, meta)
            }.toList().sortedBy { it.second }
        require(plans.map { it.second }.distinct().size == plans.size) { "Duplicate shot IDs" }
        // Only this owned, generated subtree may be cleaned; never the user's source folders.
        require(outputRoot.canonicalPath.startsWith(publicationRoot.get().asFile.canonicalPath + File.separator))
        check(!outputRoot.exists() || outputRoot.deleteRecursively()) { "Cannot clean generated shot resources" }
        outputRoot.mkdirs()
        for ((path, _, meta) in plans) {
            val publicationPaths = listOfNotNull(path, (meta["legacyAssetPath"] as? String)?.takeIf { it != path })
            for (publicationPath in publicationPaths) {
                val destination = outputRoot.resolve(publicationPath)
                destination.mkdirs()
                destination.resolve("meta.json").writeText(JsonOutput.prettyPrint(JsonOutput.toJson(meta)) + "\n")
                for (name in listOf("layout.jpg", "clip.mp4")) root.resolve("$path/$name").copyTo(destination.resolve(name))
            }
        }
        fun versionedPath(path: String, name: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            outputRoot.resolve("$path/$name").inputStream().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var count = input.read(buffer)
                while (count != -1) {
                    digest.update(buffer, 0, count)
                    count = input.read(buffer)
                }
            }
            val version = HexFormat.of().formatHex(digest.digest())
            return "/8ball/$path/$name?v=$version"
        }
        val entries = plans.map { (path, id, _) ->
                mapOf(
                    "id" to id,
                    "metaPath" to versionedPath(path, "meta.json"),
                    "imagePath" to versionedPath(path, "layout.jpg"),
                    "videoPath" to versionedPath(path, "clip.mp4"),
                )
            }.toList()

        outputRoot.resolve("index.json").apply {
            parentFile.mkdirs()
            writeText(JsonOutput.prettyPrint(JsonOutput.toJson(entries)) + "\n")
        }

        // Reuse the validated publication plan; never advertise reserved or archived shots.
        val siteOrigin = "https://guesstheshot.com"
        val sitemapUrls = listOf("$siteOrigin/", "$siteOrigin/players", "$siteOrigin/about") + plans
            .filterNot { (_, _, meta) -> meta["archived"] == true || meta["challengeOnly"] == true }
            .map { (_, id, _) -> "$siteOrigin/?shot=${URLEncoder.encode(id, StandardCharsets.UTF_8)}" }
        publicationRoot.get().asFile.resolve("public/sitemap.xml").writeText(buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            appendLine("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">")
            // IDs are restricted above and percent-encoded, so these URLs contain no XML metacharacters.
            sitemapUrls.forEach { url -> appendLine("  <url><loc>$url</loc></url>") }
            appendLine("</urlset>")
        }, Charsets.UTF_8)
    }
}

tasks.configureEach {
    if (name == "jsProcessResources") {
        dependsOn(generateEightBallManifest)
    }
}

val verifySearchDiscovery = tasks.register("verifySearchDiscovery") {
    group = "verification"
    description = "Checks the published sitemap and permissive crawler rules against the shot catalog."
    dependsOn("jsProcessResources")
    val publicResources = layout.buildDirectory.dir("processedResources/js/main/public")
    doLast {
        val publicRoot = publicResources.get().asFile
        val xmlFactory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
        val document = xmlFactory.newDocumentBuilder().parse(publicRoot.resolve("sitemap.xml"))
        val namespace = "http://www.sitemaps.org/schemas/sitemap/0.9"
        check(document.documentElement.localName == "urlset" && document.documentElement.namespaceURI == namespace) {
            "Sitemap must be an XML sitemap using the standard namespace"
        }
        val locations = document.getElementsByTagNameNS(namespace, "loc")
        val urls = (0 until locations.length).map { locations.item(it).textContent }
        val manifest = JsonSlurper().parse(publicRoot.resolve("8ball/index.json")) as List<*>
        val practiceIds = manifest.map { it as Map<*, *> }.filter { entry ->
            val metaPath = (entry["metaPath"] as String).substringBefore('?').removePrefix("/")
            val meta = JsonSlurper().parse(publicRoot.resolve(metaPath)) as Map<*, *>
            meta["archived"] != true && meta["challengeOnly"] != true
        }.map { it["id"] as String }
        val expectedUrls = listOf("https://guesstheshot.com/", "https://guesstheshot.com/players", "https://guesstheshot.com/about") +
            practiceIds.map { "https://guesstheshot.com/?shot=${URLEncoder.encode(it, StandardCharsets.UTF_8)}" }
        check(urls == expectedUrls && urls.distinct().size == urls.size) {
            "Sitemap must contain exactly the homepage, player selection, About page and unique public practice shots"
        }
        val robotsRules = publicRoot.resolve("robots.txt").readLines(Charsets.UTF_8)
            .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        check(robotsRules == listOf("User-agent: *", "Allow: /", "Sitemap: https://guesstheshot.com/sitemap.xml")) {
            "robots.txt must allow crawling and point to the production sitemap"
        }
        val favicon = javax.imageio.ImageIO.read(publicRoot.resolve("images/guess-the-shot-favicon.png"))
        check(favicon != null && favicon.width == 96 && favicon.height == 96) {
            "The search favicon must be a valid 96x96 PNG"
        }
        logger.lifecycle("Verified ${urls.size} sitemap URLs (${practiceIds.size} public practice shots) and robots.txt")
    }
}

tasks.named("check") {
    dependsOn(verifySearchDiscovery)
}

kobweb {
    app {
        index {
            description.set("Practice 8-ball, 9-ball and 10-ball pattern play. Predict the expert’s next shot, then watch the video to see what happens.")
            faviconPath.set("/images/guess-the-shot-favicon.png")
        }
    }
}

kotlin {
    configAsKobwebApplication("eighballpatterns")

    sourceSets {
        jsMain {
            resources.srcDir(generatedShotResources)
            // Raw match folders may contain source.mp4, screenshots and unreviewed shots.
            // Only the curated generated copies above are published, even after copying a whole match.
            val rawRoot = rawShotResources.asFile.toPath()
            resources.exclude { it.file.toPath().startsWith(rawRoot) }
        }

        jsMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.html.core)
            implementation(libs.kobweb.core)
            implementation(libs.kobweb.silk)
            implementation(libs.silk.icons.fa)
            implementation(npm("firebase", "13.0.0"))
        }

        jsTest.dependencies {
            implementation(kotlin("test"))
        }

    }
}
