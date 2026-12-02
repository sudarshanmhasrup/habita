package dev.habita.app.core.update

import dev.habita.app.shared.api.AppRelease
import kotlin.test.Test
import kotlin.test.assertEquals

class AppUpdatesTest {
    private fun release(versionCode: Int) = AppRelease(
        versionCode = versionCode,
        versionName = "1.0.0 ($versionCode)",
        sha256 = "abc",
        sizeBytes = 100,
        publishedAt = 0,
    )

    private fun check(current: UpdateState, latest: AppRelease?, installed: Int = 100, afterInstallScreen: Boolean = false) =
        AppUpdates.stateAfterCheck(current, latest, installed, afterInstallScreen)

    @Test
    fun `a newer build is offered`() {
        assertEquals(UpdateState.Available(release(101)), check(UpdateState.None, release(101)))
    }

    @Test
    fun `the same or an older build, or none, offers nothing`() {
        assertEquals(UpdateState.None, check(UpdateState.None, release(100)))
        assertEquals(UpdateState.None, check(UpdateState.None, release(99)))
        assertEquals(UpdateState.None, check(UpdateState.None, null))
    }

    @Test
    fun `a build that was offered is withdrawn when the server no longer has a newer one`() {
        assertEquals(UpdateState.None, check(UpdateState.Available(release(101)), null))
    }

    @Test
    fun `a failed update is offered again`() {
        val failed = UpdateState.Failed(release(101), "Couldn't download the update.")
        assertEquals(UpdateState.Available(release(102)), check(failed, release(102)))
    }

    @Test
    fun `a download in progress is never replaced`() {
        val downloading = UpdateState.Downloading(release(101), 0.4f)
        assertEquals(downloading, check(downloading, release(102)))
        assertEquals(downloading, check(downloading, release(102), afterInstallScreen = true))
    }

    @Test
    fun `an install handed to the system stays while the app is behind its screen`() {
        val installing = UpdateState.Installing(release(101), "Confirm the install when Android asks.")
        assertEquals(installing, check(installing, release(101)))
    }

    @Test
    fun `coming back after the install screen offers the update again`() {
        val installing = UpdateState.Installing(release(101), "Confirm the install when Android asks.")
        assertEquals(UpdateState.Available(release(101)), check(installing, release(101), afterInstallScreen = true))
    }
}