package dev.habita.app.desktop

import dev.habita.app.core.update.UpdateException
import dev.habita.app.shared.api.AppRelease
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class DesktopAppInstallerTest {
    private val folder: File = Files.createTempDirectory("habita-updates-test").toFile()
    private val installer = DesktopAppInstaller(DesktopSystem.LINUX, versionCode = 100, quit = {}, updatesFolder = folder)

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    private fun build(seed: Int) = ByteArray(4096) { (it * seed).toByte() }

    private fun release(bytes: ByteArray, versionCode: Int = 101) = AppRelease(
        versionCode = versionCode,
        versionName = "1.0.0 ($versionCode)",
        sha256 = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) },
        sizeBytes = bytes.size.toLong(),
        publishedAt = 0,
    )

    /** Counts how many times the installer asked to download. */
    private class Server(private val bytes: ByteArray) {
        var downloads = 0

        suspend fun download(onProgress: (Float) -> Unit, write: (ByteArray, Int) -> Unit) {
            downloads++
            onProgress(1f)
            write(bytes, bytes.size)
        }
    }

    private fun fetch(release: AppRelease, server: Server): File = runBlocking {
        installer.downloadChecked(release, server::download) {}
    }

    @Test
    fun `a build is downloaded, checked and kept under its version`() {
        val bytes = build(7)
        val server = Server(bytes)

        val file = fetch(release(bytes), server)

        assertEquals("habita-101.deb", file.name)
        assertContentEquals(bytes, file.readBytes())
        assertEquals(1, server.downloads)
        assertEquals(listOf("habita-101.deb"), folder.list()!!.toList(), "No half file is left behind")
    }

    @Test
    fun `a finished download is reused instead of downloaded again`() {
        val bytes = build(7)
        val server = Server(bytes)

        fetch(release(bytes), server)
        fetch(release(bytes), server)

        assertEquals(1, server.downloads)
    }

    @Test
    fun `a damaged copy of the same size is downloaded again`() {
        val bytes = build(7)
        val server = Server(bytes)
        val file = fetch(release(bytes), server)
        file.writeBytes(build(9))

        val again = fetch(release(bytes), server)

        assertEquals(2, server.downloads)
        assertContentEquals(bytes, again.readBytes())
    }

    @Test
    fun `a damaged download is refused and leaves nothing behind`() {
        val server = Server(build(9))

        assertFailsWith<UpdateException> { fetch(release(build(7)), server) }

        assertEquals(emptyList(), folder.list()!!.toList())
    }

    @Test
    fun `older builds and leftovers are cleared out`() {
        val old = File(folder, "habita-99.deb").apply { writeBytes(build(3)) }
        val script = File(folder, "install.sh").apply { writeText("#!/bin/bash") }
        val bytes = build(7)

        fetch(release(bytes), Server(bytes))

        assertFalse(old.exists())
        assertFalse(script.exists())
    }
}