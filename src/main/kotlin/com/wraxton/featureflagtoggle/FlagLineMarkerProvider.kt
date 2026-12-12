package com.wraxton.featureflagtoggle

import com.intellij.codeInsight.daemon.LineMarkerInfo
import com.intellij.codeInsight.daemon.LineMarkerProviderDescriptor
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.util.text.StringUtil
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.php.lang.psi.elements.ArrayHashElement

/** A flag icon beside each flag. Clicking it cycles the value. */
class FlagLineMarkerProvider : LineMarkerProviderDescriptor() {
    override fun getName() = "Feature flag toggle"

    override fun getIcon() = FlagState.ON.icon

    override fun getLineMarkerInfo(element: PsiElement): LineMarkerInfo<*>? = null

    // The slow pass gets every element at once, so the file check runs once.
    override fun collectSlowLineMarkers(elements: MutableList<out PsiElement>, result: MutableCollection<in LineMarkerInfo<*>>) {
        val file = elements.firstOrNull()?.containingFile ?: return
        if (!isFlagFile(file)) return
        for (element in elements) {
            val flag = flagAt(element) ?: continue
            val name = "Feature flag ${flag.key}"
            result += LineMarkerInfo(
                element, element.textRange, flag.state.icon,
                { anchor -> flagAt(anchor)?.let { "<html>Click to set <code>${StringUtil.escapeXmlEntities(it.nextValue())}</code></html>" } },
                { _, anchor ->
                    // PSI offsets are stale until edits are committed, which can invalidate the anchor.
                    PsiDocumentManager.getInstance(anchor.project).commitAllDocuments()
                    if (anchor.isValid) flagAt(anchor)?.cycle()
                },
                GutterIconRenderer.Alignment.CENTER,
                { name },
            )
        }
    }
}

/** The flag whose key starts at this leaf. Markers must sit on leaves. */
private fun flagAt(leaf: PsiElement): FeatureFlag? {
    val entry = PsiTreeUtil.getParentOfType(leaf, ArrayHashElement::class.java) ?: return null
    return if (entry.key?.firstChild === leaf) FeatureFlag.of(entry) else null
}
