package dev.shipit.lint

import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import org.jetbrains.uast.UCallExpression

class FeatureDiskIoDetector : Detector(), SourceCodeScanner {

    override fun getApplicableMethodNames(): List<String> {
        return listOf("readText", "readBytes", "readLines")
    }

    override fun visitMethodCall(
        context: JavaContext,
        node: UCallExpression,
        method: PsiMethod,
    ) {
        val owner = method.containingClass?.qualifiedName.orEmpty()
        val callerPackage = context.uastFile?.packageName.orEmpty()
        if (!owner.startsWith(KOTLIN_FILE_IO)) {
            return
        }
        if (callerPackage.startsWith(PLATFORM_PACKAGE)) {
            return
        }
        context.report(
            ISSUE,
            node,
            context.getLocation(node),
            "Feature code reads files directly. Use PlatformFiles.",
        )
    }

    companion object {
        private const val KOTLIN_FILE_IO = "kotlin.io.FilesKt"
        private const val PLATFORM_PACKAGE = "dev.shipit.demo.platform"

        val ISSUE: Issue = Issue.create(
            id = "FeatureDiskIo",
            briefDescription = "File read outside the platform layer",
            explanation = """
                Feature modules must read files through PlatformFiles,
                which moves the read off the main thread. A direct
                File.readText() inside a suspend function still runs on
                whatever thread called it, which is usually main.
                """,
            category = Category.PERFORMANCE,
            priority = 8,
            severity = Severity.ERROR,
            implementation = Implementation(
                FeatureDiskIoDetector::class.java,
                Scope.JAVA_FILE_SCOPE,
            ),
        )
    }
}
