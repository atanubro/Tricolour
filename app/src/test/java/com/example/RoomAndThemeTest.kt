package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.AppDatabase
import com.example.core.data.Category
import com.example.core.data.Design
import com.example.core.data.OfflineFirstCategoryRepository
import com.example.core.data.OfflineFirstDesignRepository
import com.example.core.data.OfflineFirstPaletteRepository
import com.example.core.data.Palette
import com.example.core.engine.OfficialFlagColors
import com.example.core.engine.TricolourPalette
import com.example.ui.theme.TricolourDarkColorScheme
import com.example.ui.theme.TricolourLightColorScheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomAndThemeTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var categoryRepo: OfflineFirstCategoryRepository
    private lateinit var paletteRepo: OfflineFirstPaletteRepository
    private lateinit var designRepo: OfflineFirstDesignRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        categoryRepo = OfflineFirstCategoryRepository(db.categoryDao())
        paletteRepo = OfflineFirstPaletteRepository(db.paletteDao())
        designRepo = OfflineFirstDesignRepository(
            context = context,
            designDao = db.designDao(),
            categoryDao = db.categoryDao(),
            paletteDao = db.paletteDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun repositoriesSeedAndPersistCategoriesPalettesAndDesignsOffline() = runTest {
        categoryRepo.ensureDefaultCategoriesSeeded()
        paletteRepo.ensureDefaultPalettesSeeded()

        val categories = categoryRepo.allCategories.first()
        val palettes = paletteRepo.allPalettes.first()
        assertTrue("Expected seeded categories", categories.size >= 10)
        assertTrue("Expected seeded palettes", palettes.size >= 5)

        val official = palettes.firstOrNull { it.isOfficialTricolour }
        assertNotNull("Expected official Tricolour palette", official)
        assertEquals(OfficialFlagColors.SAFFRON, official!!.saffronColorArgb)
        assertEquals(OfficialFlagColors.WHITE, official.whiteColorArgb)
        assertEquals(OfficialFlagColors.INDIA_GREEN, official.greenColorArgb)
        assertEquals(OfficialFlagColors.ASHOKA_NAVY, official.navyColorArgb)

        val customCatId = categoryRepo.createCustomCategory(
            name = "Independence Day School Finals",
            description = "Custom competition track",
            isCompetition = true
        )
        val customPalId = paletteRepo.saveCustomPalette(
            name = "Ceremonial Gold Tricolour",
            colors = TricolourPalette()
        )

        val generatedId = designRepo.upsertDesign(
            Design(
                designCode = "TRI-GEN-01",
                title = "Lotus Mandala",
                styleName = "Lotus Inspired",
                categoryName = "Independence Day School Finals",
                categoryId = customCatId,
                paletteId = customPalId,
                isUserCreated = false,
                designConfigJson = "{}"
            )
        )
        val userArtworkId = designRepo.upsertDesign(
            Design(
                designCode = "TRI-ART-02",
                title = "Hand-Drawn Peacock Poster",
                styleName = "Freeform Artistic",
                categoryName = "Independence Day School Finals",
                categoryId = customCatId,
                paletteId = official.id,
                isUserCreated = true,
                designConfigJson = "{}"
            )
        )

        assertTrue(generatedId > 0L)
        assertTrue(userArtworkId > 0L)
        assertEquals(2, designRepo.getDesignsByCategory(customCatId).first().size)
        assertEquals(1, designRepo.getDesignsByPalette(customPalId).first().size)
        assertEquals(1, designRepo.generatedDesigns.first().size)
        assertEquals(1, designRepo.userCreatedDesigns.first().size)

        // Deleting a category should preserve the design and null out its foreign key
        categoryRepo.deleteCategoryById(customCatId)
        val retained = designRepo.getDesignById(generatedId)
        assertNotNull(retained)
        assertNull(retained!!.categoryId)
    }

    @Test
    fun material3ThemeUsesExactTricolourBrandColors() {
        val saffron = Color(0xFFFF9933)
        val white = Color(0xFFFFFFFF)
        val indiaGreen = Color(0xFF138808)
        val navyBlue = Color(0xFF000080)

        assertEquals(saffron, TricolourLightColorScheme.primary)
        assertEquals(navyBlue, TricolourLightColorScheme.onPrimary)
        assertEquals(indiaGreen, TricolourLightColorScheme.secondary)
        assertEquals(white, TricolourLightColorScheme.onSecondary)
        assertEquals(navyBlue, TricolourLightColorScheme.tertiary)
        assertEquals(white, TricolourLightColorScheme.onTertiary)
        assertEquals(white, TricolourLightColorScheme.background)
        assertEquals(white, TricolourLightColorScheme.surface)

        assertEquals(saffron, TricolourDarkColorScheme.primary)
        assertEquals(navyBlue, TricolourDarkColorScheme.onPrimary)
        assertEquals(indiaGreen, TricolourDarkColorScheme.secondaryContainer)
        assertEquals(navyBlue, TricolourDarkColorScheme.tertiaryContainer)
        assertEquals(white, TricolourDarkColorScheme.onSurface)
    }
}
