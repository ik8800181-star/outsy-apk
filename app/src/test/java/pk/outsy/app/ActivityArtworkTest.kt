package pk.outsy.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.ui.components.drawableForCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ActivityArtworkTest {
    @Test
    fun everyCategoryHasItsOwnPackagedPng() {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        val pictures = mutableSetOf<String>()
        for (category in ActivityCategory.entries) {
            val id = drawableForCategory(category)
            assertEquals("activity_" + category.name.lowercase(), resources.getResourceEntryName(id))
            val digest = resources.openRawResource(id).use {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes()).contentToString()
            }
            org.junit.Assert.assertTrue("Duplicate art for $category", pictures.add(digest))
            DataInputStream(resources.openRawResource(id)).use { input ->
                assertEquals("PNG signature for " + category.name, 0x89504E47.toInt(), input.readInt())
            }
        }
    }
}
