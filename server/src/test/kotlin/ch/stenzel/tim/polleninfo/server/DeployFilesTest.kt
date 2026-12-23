package ch.stenzel.tim.polleninfo.server

import ch.stenzel.tim.polleninfo.server.alarm.scheduler.TICK_STOP_TIMEOUT
import ch.stenzel.tim.polleninfo.server.alarm.store.TestPostgres
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * Pins the values the compose files share with the server's code, so a version bump or a longer
 * shutdown on one side cannot silently leave the other behind. Reads the files as text; no Docker.
 */
class DeployFilesTest {

    private fun deployFile(name: String): String = Files.readString(Path.of("../deploy", name))

    private fun postgresImages(file: String): List<String> =
        Regex("""^\s*image:\s*(postgres:\S+)""", RegexOption.MULTILINE)
            .findAll(deployFile(file))
            .map { it.groupValues[1] }
            .toList()

    @Test
    fun `the production stack runs the Postgres version the database tests run`() {
        assertEquals(listOf(TestPostgres.IMAGE), postgresImages("compose.yaml"))
    }

    @Test
    fun `the development database runs the Postgres version the database tests run`() {
        assertEquals(listOf(TestPostgres.IMAGE), postgresImages("compose.dev.yaml"))
    }

    /**
     * The services of a compose file, each with the text of its block: the lines indented under
     * `services:` from one two-space-indented name to the next.
     */
    private fun services(file: String): Map<String, String> {
        val lines = deployFile(file).lines()
        val start = lines.indexOf("services:")
        val body = lines.drop(start + 1).takeWhile { it.isEmpty() || it.startsWith(" ") || it.startsWith("#") }
        val services = linkedMapOf<String, StringBuilder>()
        var current: StringBuilder? = null
        for (line in body) {
            val name = Regex("""^ {2}([a-z_]+):\s*$""").find(line)?.groupValues?.get(1)
            if (name != null) current = StringBuilder().also { services[name] = it } else current?.appendLine(line)
        }
        return services.mapValues { it.value.toString() }
    }

    /** The site block of the Caddyfile that opens with [address], up to its closing brace. */
    private fun caddySiteBlock(address: String): String {
        val caddyfile = deployFile("caddy/Caddyfile")
        val start = caddyfile.lines().indexOfFirst { it.startsWith("$address {") }
        assertTrue(start >= 0, "the Caddyfile has no site block for $address")
        return caddyfile.lines().drop(start).takeWhile { it != "}" }.joinToString("\n")
    }

    @Test
    fun `only caddy publishes ports in the production stack`() {
        val services = services("compose.yaml")
        assertEquals(setOf("caddy", "server", "postgres"), services.keys)
        assertEquals(listOf("caddy"), services.filterValues { Regex("""^\s+ports:""", RegexOption.MULTILINE).containsMatchIn(it) }.keys.toList())
    }

    @Test
    fun `only caddy publishes ports in the local stack`() {
        assertTrue(services("compose.local.yaml").values.none { Regex("""^\s+ports:""", RegexOption.MULTILINE).containsMatchIn(it) })
    }

    @Test
    fun `caddy mounts the website read-only and nothing else does`() {
        val services = services("compose.yaml")
        assertTrue("- ./site:/srv/site:ro" in services.getValue("caddy"), services.getValue("caddy"))
        assertEquals(listOf("caddy"), services.filterValues { "/srv/site" in it }.keys.toList())
        assertTrue(":/srv/site:ro" in services("compose.local.yaml").getValue("caddy"))
    }

    @Test
    fun `the website block sends the content security policy and keeps no access log`() {
        val website = caddySiteBlock("{\$WEB_SITE_ADDRESS:polleninfo.ch}")
        assertTrue("import website_headers" in website, website)
        val headers = deployFile("caddy/Caddyfile").substringAfter("(website_headers) {").substringBefore("\n}")
        assertTrue(
            Regex("""Content-Security-Policy "default-src 'self';[^"]*script-src 'none';[^"]*frame-ancestors 'none'"""").containsMatchIn(headers),
            headers,
        )
        for (header in listOf("Strict-Transport-Security", "X-Content-Type-Options nosniff", "Referrer-Policy no-referrer", "-Server", "-Via")) {
            assertTrue(header in headers, "the website's headers lack $header")
        }
        assertTrue(
            Regex("""^\s*log\b""", RegexOption.MULTILINE).findAll(deployFile("caddy/Caddyfile")).none(),
            "the Caddyfile must not have a log directive: no access log for the API or the website",
        )
    }

    /** iOS saves a login only when the website's file, the entitlement and the Swift call name each other. */
    @Test
    fun `the association file names the iPhone apps that ask for the website's logins`() {
        fun iosFile(name: String) = Files.readString(Path.of("../iosApp", name))
        val website = caddySiteBlock("{\$WEB_SITE_ADDRESS:polleninfo.ch}")
        val base = Regex("""^BUNDLE_ID_BASE = (\S+)$""", RegexOption.MULTILINE).find(iosFile("Config/Base.xcconfig"))?.groupValues?.get(1)
        val debugSuffix = Regex("""^APP_BUNDLE_IDENTIFIER = \$\(BUNDLE_ID_BASE\)(\S+)$""", RegexOption.MULTILINE)
            .find(iosFile("Config/Debug.xcconfig"))?.groupValues?.get(1)

        val team = "{\$APPLE_TEAM_ID}"
        assertTrue("""{"webcredentials":{"apps":["$team.$base","$team.$base$debugSuffix"]}}""" in website, website)
        assertTrue("APPLE_TEAM_ID: \${APPLE_TEAM_ID:-}" in services("compose.yaml").getValue("caddy"), "Caddy gets the team ID, optional")

        assertTrue("ASSOCIATED_DOMAIN = webcredentials:polleninfo.ch\n" in iosFile("Config/Release.xcconfig"))
        assertTrue("ASSOCIATED_DOMAIN = webcredentials:polleninfo.ch?mode=developer\n" in iosFile("Config/Debug.xcconfig"))
        assertTrue("<string>\$(ASSOCIATED_DOMAIN)</string>" in iosFile("Config/Entitlements/PollenInfo.entitlements"))
        assertTrue("host = \"polleninfo.ch\"" in iosFile("iosApp/CredentialBridge.swift"))
    }

    @Test
    fun `the API block is not touched by the website`() {
        val api = caddySiteBlock("{\$SITE_ADDRESS:api.polleninfo.ch}")
        assertTrue("reverse_proxy server:8080" in api)
        assertTrue("/srv/site" !in api && "Content-Security-Policy" !in api, api)
    }

    @Test
    fun `deploy copies the website and checks it is clean and answering`() {
        val script = deployFile("deploy.sh")
        assertTrue("web_src=../web/src" in script, "deploy.sh names the website's folder")
        assertTrue(Regex("""tar [^\n]*-C "\${'$'}here/\${'$'}web_src" site""").findAll(script).count() == 2, "both tar variants pack site/")
        assertTrue(""""${'$'}web_src/site")""" in script, "the clean-checkout check covers the website")
        assertTrue("""find site -mindepth 1 -delete""" in script, "a deleted page disappears on the server")
        assertTrue(""""${'$'}web_url/en/"""" in script, "the website is checked after the deploy")
    }

    @Test
    fun `deploy never packs the demo seeding script`() {
        val script = deployFile("deploy.sh")
        val files = Regex("""^files=\((.*)\)$""", RegexOption.MULTILINE).find(script)?.groupValues?.get(1)

        assertEquals("compose.yaml caddy postgres install-secrets.sh .env.example", files, "the stack files deploy.sh copies")
        assertTrue("demo" !in script, "deploy.sh names nothing of deploy/demo")
        assertTrue(Files.exists(Path.of("../deploy/demo/seed-demo.sh")), "the script this guards against exists")
    }

    @Test
    fun `the demo seeding script refuses any backend but a local one`() {
        val script = deployFile("demo/seed-demo.sh")

        assertTrue("http://localhost:* | http://127.0.0.1:*) ;;" in script)
        assertTrue("""compose_file="${'$'}here/../compose.dev.yaml"""" in script, "only the dev database")
    }

    @Test
    fun `the server's stop grace period covers a running tick plus the Netty and application shutdown`() {
        val gracePeriod = Regex("""stop_grace_period:\s*(\d+)s""")
            .find(deployFile("compose.yaml"))
            ?.groupValues?.get(1)?.toInt()?.seconds
        val shutdownAroundTheTick = 12.seconds // Netty: 2 s grace + 5 s timeout; application: 5 s
        assertTrue(
            gracePeriod != null && gracePeriod > TICK_STOP_TIMEOUT + shutdownAroundTheTick,
            "stop_grace_period $gracePeriod must exceed ${TICK_STOP_TIMEOUT + shutdownAroundTheTick}",
        )
    }
}
