package com.wraxton.featureflagtoggle

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.LabelPosition
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.dsl.builder.rows

private const val FILES_KEY = "featureFlagToggle.files"
private const val DEFAULT_FILES = "config/features.php"

/** Flag file patterns, one per line. Per user and project, in `.idea/workspace.xml`. */
var Project.flagFiles: String
    get() = PropertiesComponent.getInstance(this).getValue(FILES_KEY, DEFAULT_FILES)
    set(value) = PropertiesComponent.getInstance(this).setValue(FILES_KEY, value, DEFAULT_FILES)

/** Each pattern matches the end of the path. `*` matches within a single name. */
fun isFlagFile(file: PsiFile): Boolean {
    val path = file.virtualFile?.path ?: return false
    return file.project.flagFiles.lines().map(String::trim).filter(String::isNotEmpty).any { pattern ->
        Regex(".*/" + pattern.trimStart('/').split('*').joinToString("[^/]*") { Regex.escape(it) }).matches(path)
    }
}

class FlagConfigurable(private val project: Project) : BoundConfigurable("Feature Flag Toggle") {
    override fun createPanel() = panel {
        row {
            textArea()
                .label("Flag files:", LabelPosition.TOP)
                .bindText(project::flagFiles)
                .rows(4)
                .align(AlignX.FILL)
                .comment("One per line, matched against the end of the file path. <code>*</code> matches any name, e.g. <code>modules/*/features.php</code>")
        }
        onApply { DaemonCodeAnalyzer.getInstance(project).restart("Feature flag files changed") }
    }
}
