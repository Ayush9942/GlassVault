package com.example.autofill

import android.app.assist.AssistStructure
import android.os.Build
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

enum class AutofillFieldKind {
    USERNAME,
    EMAIL,
    PASSWORD,
    NEW_PASSWORD,
    NONE
}

/**
 * Pure-Kotlin heuristic classifier for form fields across native Android apps,
 * WebViews, Chrome, Firefox, Edge, Brave, and Samsung Internet.
 */
object AutofillFieldClassifier {

    private val IGNORED_KEYWORDS = listOf(
        "search", "query", "otp", "totp", "2fa", "mfa", "pin_code", "verification",
        "verify_code", "captcha", "coupon", "promo", "cvv", "cvc", "card_number",
        "creditcard", "cc-number", "postal", "zipcode"
    )

    private val PASSWORD_KEYWORDS = listOf(
        "password", "passwd", "passcode", "pwd", "passphrase"
    )

    private val NEW_PASSWORD_KEYWORDS = listOf(
        "new_password", "new-password", "newpassword", "confirm_password",
        "confirmpassword", "repeat_password", "create_password", "signup_password"
    )

    private val EMAIL_KEYWORDS = listOf(
        "email", "e-mail", "e_mail", "mail"
    )

    private val USERNAME_KEYWORDS = listOf(
        "username", "user_name", "user-name", "userid", "user_id",
        "login", "account", "identifier", "handle", "member_id", "phone", "mobile"
    )

    fun classify(
        autofillHints: Array<String>?,
        inputType: Int,
        htmlTag: String?,
        htmlType: String?,
        htmlAutocomplete: String?,
        htmlName: String?,
        idEntry: String?,
        hint: String?
    ): AutofillFieldKind {
        // 1. Official Android Autofill Hints (highest accuracy)
        if (!autofillHints.isNullOrEmpty()) {
            for (rawHint in autofillHints) {
                val h = rawHint.trim().lowercase()
                when {
                    h.contains("newpassword") || h == "new-password" -> return AutofillFieldKind.NEW_PASSWORD
                    h.contains("password") -> return AutofillFieldKind.PASSWORD
                    h.contains("email") -> return AutofillFieldKind.EMAIL
                    h.contains("username") || h == "phone" || h == "phonenumber" -> return AutofillFieldKind.USERNAME
                    h.contains("creditcard") || h.contains("otp") || h.contains("sms") -> return AutofillFieldKind.NONE
                }
            }
        }

        // 2. HTML metadata (Chrome, WebViews, compatible browsers)
        val normHtmlTag = htmlTag?.lowercase().orEmpty()
        val normHtmlType = htmlType?.lowercase().orEmpty()
        val normAutocomplete = htmlAutocomplete?.lowercase().orEmpty()

        if (normAutocomplete.contains("one-time-code") || normAutocomplete.contains("cc-")) {
            return AutofillFieldKind.NONE
        }
        if (normAutocomplete.contains("new-password")) return AutofillFieldKind.NEW_PASSWORD
        if (normAutocomplete.contains("current-password")) return AutofillFieldKind.PASSWORD
        if (normAutocomplete.contains("email")) return AutofillFieldKind.EMAIL
        if (normAutocomplete.contains("username")) return AutofillFieldKind.USERNAME

        if (normHtmlTag == "input") {
            when (normHtmlType) {
                "password" -> return AutofillFieldKind.PASSWORD
                "email" -> return AutofillFieldKind.EMAIL
                "search", "hidden", "submit", "button", "checkbox", "radio", "file", "date", "number" ->
                    return AutofillFieldKind.NONE
            }
        }

        // 3. Android InputType checks
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (inputClass == InputType.TYPE_CLASS_TEXT) {
            if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            ) {
                return AutofillFieldKind.PASSWORD
            }
            if (variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            ) {
                return AutofillFieldKind.EMAIL
            }
        } else if (inputClass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        ) {
            return AutofillFieldKind.PASSWORD
        }

        // 4. Heuristic keyword matching on idEntry, hint, and HTML name
        val combined = listOfNotNull(idEntry, hint, htmlName)
            .joinToString(" ")
            .lowercase()
            .trim()

        if (combined.isEmpty()) return AutofillFieldKind.NONE
        if (IGNORED_KEYWORDS.any { combined.contains(it) }) return AutofillFieldKind.NONE

        if (NEW_PASSWORD_KEYWORDS.any { combined.contains(it) }) return AutofillFieldKind.NEW_PASSWORD
        if (PASSWORD_KEYWORDS.any { combined.contains(it) }) return AutofillFieldKind.PASSWORD
        if (EMAIL_KEYWORDS.any { combined.contains(it) }) return AutofillFieldKind.EMAIL
        if (USERNAME_KEYWORDS.any { combined.contains(it) }) return AutofillFieldKind.USERNAME

        return AutofillFieldKind.NONE
    }
}

@RequiresApi(Build.VERSION_CODES.O)
data class ParsedAutofillStructure(
    val packageName: String,
    val webDomain: String?,
    val usernameIds: List<AutofillId>,
    val emailIds: List<AutofillId>,
    val passwordIds: List<AutofillId>,
    val extractedUsername: String,
    val extractedPassword: String,
    val isRegistrationForm: Boolean
) {
    val allUsernameLikeIds: List<AutofillId>
        get() = (usernameIds + emailIds).distinct()

    val hasFillableFields: Boolean
        get() = passwordIds.isNotEmpty() || allUsernameLikeIds.isNotEmpty()
}

@RequiresApi(Build.VERSION_CODES.O)
object AutofillStructureParser {

    fun parse(structure: AssistStructure): ParsedAutofillStructure {
        val activityPackage = structure.activityComponent?.packageName.orEmpty()
        var detectedPackage = activityPackage
        var webDomain: String? = null

        val usernameIds = mutableListOf<AutofillId>()
        val emailIds = mutableListOf<AutofillId>()
        val passwordIds = mutableListOf<AutofillId>()
        var extractedUsername = ""
        var extractedPassword = ""
        var sawNewPasswordHint = false

        fun traverse(node: AssistStructure.ViewNode) {
            // Capture web domain if present on WebView or browser virtual hierarchy
            val nodeDomain = node.webDomain
            if (!nodeDomain.isNullOrBlank() && webDomain.isNullOrBlank()) {
                webDomain = nodeDomain
            }
            if (detectedPackage.isBlank()) {
                val idPkg = node.idPackage
                if (!idPkg.isNullOrBlank() && idPkg != "android") {
                    detectedPackage = idPkg
                }
            }

            val autofillId = node.autofillId
            val isEditable = node.autofillType == View.AUTOFILL_TYPE_TEXT ||
                node.className?.contains("EditText", ignoreCase = true) == true ||
                node.htmlInfo?.tag?.equals("input", ignoreCase = true) == true

            if (autofillId != null && isEditable && node.visibility == View.VISIBLE) {
                val htmlAttrs = node.htmlInfo?.attributes?.associate {
                    (it.first?.lowercase().orEmpty()) to (it.second.orEmpty())
                }.orEmpty()

                val kind = AutofillFieldClassifier.classify(
                    autofillHints = node.autofillHints,
                    inputType = node.inputType,
                    htmlTag = node.htmlInfo?.tag,
                    htmlType = htmlAttrs["type"],
                    htmlAutocomplete = htmlAttrs["autocomplete"],
                    htmlName = htmlAttrs["name"] ?: htmlAttrs["id"],
                    idEntry = node.idEntry,
                    hint = node.hint
                )

                val currentText = extractNodeText(node)

                when (kind) {
                    AutofillFieldKind.PASSWORD -> {
                        passwordIds.add(autofillId)
                        if (currentText.isNotEmpty() && extractedPassword.isEmpty()) {
                            extractedPassword = currentText
                        }
                    }
                    AutofillFieldKind.NEW_PASSWORD -> {
                        sawNewPasswordHint = true
                        passwordIds.add(autofillId)
                        if (currentText.isNotEmpty() && extractedPassword.isEmpty()) {
                            extractedPassword = currentText
                        }
                    }
                    AutofillFieldKind.EMAIL -> {
                        emailIds.add(autofillId)
                        if (currentText.isNotBlank() && extractedUsername.isEmpty()) {
                            extractedUsername = currentText.trim()
                        }
                    }
                    AutofillFieldKind.USERNAME -> {
                        usernameIds.add(autofillId)
                        if (currentText.isNotBlank() && extractedUsername.isEmpty()) {
                            extractedUsername = currentText.trim()
                        }
                    }
                    AutofillFieldKind.NONE -> Unit
                }
            }

            for (i in 0 until node.childCount) {
                node.getChildAt(i)?.let { traverse(it) }
            }
        }

        for (i in 0 until structure.windowNodeCount) {
            val windowNode = structure.getWindowNodeAt(i) ?: continue
            val root = windowNode.rootViewNode ?: continue
            val title = windowNode.title?.toString().orEmpty()
            // Skip Android system bars and soft keyboard windows
            if (title.equals("InputMethod", ignoreCase = true) ||
                title.equals("StatusBar", ignoreCase = true) ||
                title.equals("NavigationBar", ignoreCase = true)
            ) {
                continue
            }
            traverse(root)
        }

        val uniquePasswords = passwordIds.distinct()
        val isRegistration = sawNewPasswordHint || uniquePasswords.size >= 2

        return ParsedAutofillStructure(
            packageName = detectedPackage.ifBlank { activityPackage },
            webDomain = webDomain,
            usernameIds = usernameIds.distinct(),
            emailIds = emailIds.distinct(),
            passwordIds = uniquePasswords,
            extractedUsername = extractedUsername,
            extractedPassword = extractedPassword,
            isRegistrationForm = isRegistration
        )
    }

    private fun extractNodeText(node: AssistStructure.ViewNode): String {
        val afValue = node.autofillValue
        if (afValue != null && afValue.isText) {
            val v = afValue.textValue?.toString().orEmpty()
            if (v.isNotEmpty()) return v
        }
        return node.text?.toString().orEmpty()
    }
}
