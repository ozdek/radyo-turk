package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TagsTest {
    @Test fun classicalAsksForBothNames() {
        assertEquals(listOf("klasik", "classical"), Tags.asked("klasik"))
        assertEquals(listOf("klasik", "classical"), Tags.asked(" Klasik "))
    }

    @Test fun otherTagsAskForThemselves() {
        assertEquals(listOf("pop"), Tags.asked("pop"))
        assertEquals(listOf("rock"), Tags.asked("ROCK"))
    }

    @Test fun noTagAsksForNothing() {
        assertTrue(Tags.asked("").isEmpty())
        assertTrue(Tags.asked("  ").isEmpty())
    }

    @Test fun everyAppTagIsKnownToUs() {
        // The genre buttons of the app (ui/RadioApp.kt TAGS) must each ask for something.
        listOf("pop", "haber", "türkü", "arabesk", "rock", "klasik", "slow", "dini", "spor", "jazz")
            .forEach { assertTrue(it, Tags.asked(it).isNotEmpty()) }
    }
}
