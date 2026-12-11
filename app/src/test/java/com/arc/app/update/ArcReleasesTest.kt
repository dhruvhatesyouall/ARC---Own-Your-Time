package com.arc.app.update

import org.junit.Assert.*
import org.junit.Test

class ArcReleasesTest {
    @Test
    fun comparesNumericVersionsAndIgnoresBuildMetadata() {
        assertTrue(ArcReleases.isNewerStable("v1.10.0", "1.9"))
        assertFalse(ArcReleases.isNewerStable("v1.0.0", "1.0"))
        assertFalse(ArcReleases.isNewerStable("v1.2", "1.3+12"))
    }

    @Test
    fun offersStableToPreviewUsersButDoesNotOfferPreviewTags() {
        assertTrue(ArcReleases.isNewerStable("v1.2.0", "1.2.0-rc.1"))
        assertFalse(ArcReleases.isNewerStable("v2.0.0-beta.1", "1.0"))
        assertFalse(ArcReleases.isNewerStable("nightly", "1.0"))
    }

    @Test
    fun acceptsOnlyPublicReleasePagesOnTheArcRepository() {
        assertTrue(ArcReleases.isReleasePage(ArcReleases.REPOSITORY_URL + "/releases/tag/v1.2.0"))
        assertFalse(ArcReleases.isReleasePage(ArcReleases.REPOSITORY_URL + "/releases/download/v1.2.0/arc.apk"))
        assertFalse(ArcReleases.isReleasePage("https://github.com.example.org/dhruvhatesyouall/ARC---Own-Your-Time/releases/tag/v1.2.0"))
    }

    @Test
    fun providesShortPlainTextNotesOrAFallback() {
        assertEquals("Features\nImproved Focus", ArcReleases.summarize("## Features\n- [Improved Focus](https://example.com)"))
        assertEquals("Open the GitHub release for details.", ArcReleases.summarize("  "))
        assertEquals(280, ArcReleases.summarize("a".repeat(300)).length)
    }
}
