package com.wraxton.featureflagtoggle

import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.DumbService
import com.intellij.openapi.util.IconLoader
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.php.lang.psi.elements.ArrayHashElement
import com.jetbrains.php.lang.psi.elements.ConstantReference
import com.jetbrains.php.lang.psi.elements.PhpTypedElement
import com.jetbrains.php.lang.psi.elements.StringLiteralExpression

enum class FlagState(iconName: String) {
    ON("flagOn"), OFF("flagOff"), CONDITIONAL("flagConditional");

    val icon = IconLoader.getIcon("/icons/$iconName.svg", FlagState::class.java)
}

/** A string-keyed array entry whose value is `true`, `false` or anything PhpStorm infers as a bool. */
class FeatureFlag private constructor(val element: ArrayHashElement, val value: PsiElement, val state: FlagState) {
    val key: String get() = (element.key as StringLiteralExpression).contents

    /** Keys from the outermost array down, e.g. `backend.GH_123_THING`, so repeated keys stay distinct. */
    val path: String
        get() = generateSequence(element) { PsiTreeUtil.getParentOfType(it, ArrayHashElement::class.java) }
            .map { (it.key as? StringLiteralExpression)?.contents ?: it.key?.text.orEmpty() }
            .toList().asReversed().joinToString(".")

    /** Remembered per user and project, in `.idea/workspace.xml`. */
    private val conditionKey get() = "featureFlagToggle.condition:${element.containingFile.virtualFile?.path}#$path"

    /** Cycles true → false → condition → true. */
    fun nextValue(): String = when (state) {
        FlagState.ON -> "false"
        FlagState.OFF -> condition() ?: "true"
        FlagState.CONDITIONAL -> "true"
    }

    fun cycle() {
        val project = element.project
        val file = element.containingFile
        val next = nextValue()
        val range = value.textRange
        if (state == FlagState.CONDITIONAL) PropertiesComponent.getInstance(project).setValue(conditionKey, value.text)
        WriteCommandAction.writeCommandAction(project, file).withName("Set $key to $next").run<RuntimeException> {
            val documents = PsiDocumentManager.getInstance(project)
            val document = documents.getDocument(file) ?: return@run
            document.replaceString(range.startOffset, range.endOffset, next)
            documents.commitDocument(document)
        }
    }

    /** This flag's last condition, else the most common condition in its file. */
    private fun condition(): String? =
        PropertiesComponent.getInstance(element.project).getValue(conditionKey)
            ?: collect(element.containingFile).filter { it.state == FlagState.CONDITIONAL }
                .groupingBy { it.value.text }.eachCount().maxByOrNull { it.value }?.key

    companion object {
        fun of(element: ArrayHashElement): FeatureFlag? {
            val value = element.value?.takeIf { element.key is StringLiteralExpression } ?: return null
            val state = when {
                value is ConstantReference && value.name.equals("true", ignoreCase = true) -> FlagState.ON
                value is ConstantReference && value.name.equals("false", ignoreCase = true) -> FlagState.OFF
                value is PhpTypedElement && !DumbService.isDumb(value.project) && value.globalType.isBoolean -> FlagState.CONDITIONAL
                else -> return null
            }
            return FeatureFlag(element, value, state)
        }

        fun collect(file: PsiFile): List<FeatureFlag> =
            PsiTreeUtil.findChildrenOfType(file, ArrayHashElement::class.java).mapNotNull(::of)
    }
}
