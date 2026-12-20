package com.raphael.assistant.security

import com.raphael.assistant.data.model.CommandProposal

/**
 * Central safety policy. Used by UI before executing commands or destructive file actions.
 */
object ActionGuard {
    private val destructivePatterns = listOf(
        Regex("\\brm\\s+(-rf?|--recursive)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bmkfs\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdd\\b.*\\bof=\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(shred|wipefs)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bformat\\b", RegexOption.IGNORE_CASE),
        Regex(">\\s*/dev/"),
        Regex("\\b(curl|wget)\\b.*\\|\\s*(sh|bash)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bchmod\\s+777\\b"),
        Regex("\\bchown\\b.*\\b/\\b"),
        Regex("\\breboot\\b|\\bshutdown\\b", RegexOption.IGNORE_CASE),
        Regex("\\bgit\\s+reset\\s+--hard\\b", RegexOption.IGNORE_CASE),
        Regex("\\bgit\\s+clean\\s+-fdx\\b", RegexOption.IGNORE_CASE)
    )

    private val sensitivePathPatterns = listOf(
        Regex("(^|\\s)/sdcard($|/)", RegexOption.IGNORE_CASE),
        Regex("(^|\\s)/storage($|/)", RegexOption.IGNORE_CASE),
        Regex("(^|\\s)/data($|/)", RegexOption.IGNORE_CASE),
        Regex("(^|\\s)~/($|\\s)", RegexOption.IGNORE_CASE),
        Regex("\\.\\./")
    )

    fun assessCommand(command: String, workspacePath: String?): CommandAssessment {
        val reasons = mutableListOf<String>()
        var destructive = false

        destructivePatterns.forEach { p ->
            if (p.containsMatchIn(command)) {
                destructive = true
                reasons += "Matches destructive pattern: ${p.pattern}"
            }
        }
        sensitivePathPatterns.forEach { p ->
            if (p.containsMatchIn(command)) {
                reasons += "Touches sensitive/ambiguous path pattern: ${p.pattern}"
            }
        }
        if (workspacePath.isNullOrBlank()) {
            reasons += "No workspace selected; command would run in app-internal context."
        }
        if (command.contains("sudo") || command.contains("su ")) {
            destructive = true
            reasons += "Privilege escalation requested."
        }

        val risk = when {
            destructive -> RiskLevel.HIGH
            reasons.isNotEmpty() -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
        return CommandAssessment(risk = risk, destructive = destructive, reasons = reasons)
    }

    fun proposalFrom(command: String, reason: String, workspacePath: String?): CommandProposal {
        val assessment = assessCommand(command, workspacePath)
        return CommandProposal(
            command = command,
            reason = reason,
            workDir = workspacePath,
            destructive = assessment.destructive || assessment.risk == RiskLevel.HIGH
        )
    }
}

enum class RiskLevel { LOW, MEDIUM, HIGH }

data class CommandAssessment(
    val risk: RiskLevel,
    val destructive: Boolean,
    val reasons: List<String>
)
