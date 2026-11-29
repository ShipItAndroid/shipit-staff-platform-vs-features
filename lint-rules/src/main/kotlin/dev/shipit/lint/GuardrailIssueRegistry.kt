package dev.shipit.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API
import com.android.tools.lint.detector.api.Issue

class GuardrailIssueRegistry : IssueRegistry() {

    override val issues: List<Issue> = listOf(
        FeatureDiskIoDetector.ISSUE,
    )

    override val api: Int = CURRENT_API

    override val vendor: Vendor = Vendor(
        vendorName = "Ship It Android demo platform team",
        identifier = "shipit-guardrails",
    )
}
