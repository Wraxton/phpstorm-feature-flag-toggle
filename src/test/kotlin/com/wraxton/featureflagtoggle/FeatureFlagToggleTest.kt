package com.wraxton.featureflagtoggle

import com.intellij.openapi.command.undo.UndoManager
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class FeatureFlagToggleTest : BasePlatformTestCase() {
    override fun getTestDataPath() = "src/test/testData"

    override fun setUp() {
        super.setUp()
        // The light test project is reused between tests.
        project.flagFiles = "config/features.php"
    }

    private fun configure(path: String = "config/features.php") =
        myFixture.configureFromExistingVirtualFile(myFixture.copyFileToProject("features.php", path))

    private fun flag(path: String) = FeatureFlag.collect(myFixture.file).single { it.path == path }

    private fun value(path: String) = flag(path).value.text

    private fun gutters() = myFixture.findAllGutters().filter { it.icon in FlagState.entries.map(FlagState::icon) }

    fun testFindsFlagsWithNestedPaths() {
        configure()
        assertEquals(
            mapOf(
                "frontend.NEW_SEARCH" to FlagState.CONDITIONAL,
                "backend.FAST_EXPORT" to FlagState.ON,
                "backend.ENCRYPT_EMAILS" to FlagState.CONDITIONAL,
                "backend.CACHE_LOOKUPS" to FlagState.CONDITIONAL,
                "backend.NEW_BADGES" to FlagState.OFF,
                "backend.REMOVE_ALIASES" to FlagState.CONDITIONAL,
                "backend.NEW_SEARCH" to FlagState.CONDITIONAL,
            ),
            FeatureFlag.collect(myFixture.file).associate { it.path to it.state },
        )
    }

    fun testIconsOnlyInFlagFiles() {
        configure()
        assertEquals(7, gutters().size)
        configure("config/other.php")
        assertEmpty(gutters())
    }

    fun testMultipleFlagFilesWithWildcard() {
        project.flagFiles = "config/features.php\nmodules/*/flags.php"
        configure("modules/billing/flags.php")
        assertEquals(7, gutters().size)
        configure("modules/billing/other.php")
        assertEmpty(gutters())
    }

    fun testTooltipShowsNextValue() {
        configure()
        val tooltips = gutters().mapNotNull { it.tooltipText }
        assertEquals(5, tooltips.count { it == "<html>Click to set <code>true</code></html>" })
        assertEquals(1, tooltips.count { it == "<html>Click to set <code>false</code></html>" })
    }

    fun testCyclesTrueFalseCondition() {
        configure()
        val original = myFixture.file.text
        val path = "backend.CACHE_LOOKUPS"
        flag(path).cycle()
        assertEquals("true", value(path))
        flag(path).cycle()
        assertEquals("false", value(path))
        flag(path).cycle()
        assertEquals(original, myFixture.file.text)
    }

    fun testRestoresFlagsOwnCondition() {
        configure()
        val original = myFixture.file.text
        repeat(3) { flag("backend.REMOVE_ALIASES").cycle() }
        assertEquals(original, myFixture.file.text)
    }

    fun testFalseFlagGetsFilesMostCommonCondition() {
        configure()
        flag("backend.NEW_BADGES").cycle()
        assertEquals("\$featuresEnv !== 'production'", value("backend.NEW_BADGES"))
    }

    fun testTogglesTrueFalseWhenFileHasNoConditions() {
        myFixture.configureFromExistingVirtualFile(
            myFixture.addFileToProject("config/features.php", "<?php\nreturn ['A' => false];").virtualFile,
        )
        flag("A").cycle()
        assertEquals("true", value("A"))
        flag("A").cycle()
        assertEquals("false", value("A"))
    }

    fun testCycleIsOneUndoStep() {
        configure()
        val original = myFixture.editor.document.text
        flag("backend.NEW_BADGES").cycle()
        assertFalse(original == myFixture.editor.document.text)
        UndoManager.getInstance(project).undo(TextEditorProvider.getInstance().getTextEditor(myFixture.editor))
        assertEquals(original, myFixture.editor.document.text)
    }
}
