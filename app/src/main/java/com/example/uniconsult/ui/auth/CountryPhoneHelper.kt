package com.example.uniconsult.ui.auth

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale

object CountryPhoneHelper {
    private val countryCodeMap = mapOf(
        "AF" to "+93", "AL" to "+355", "DZ" to "+213", "AS" to "+1-684", "AD" to "+376",
        "AO" to "+244", "AI" to "+1-264", "AQ" to "+672", "AG" to "+1-268", "AR" to "+54",
        "AM" to "+374", "AW" to "+297", "AU" to "+61", "AT" to "+43", "AZ" to "+994",
        "BS" to "+1-242", "BH" to "+973", "BD" to "+880", "BB" to "+1-246", "BY" to "+375",
        "BE" to "+32", "BZ" to "+501", "BJ" to "+229", "BM" to "+1-441", "BT" to "+975",
        "BO" to "+591", "BA" to "+387", "BW" to "+267", "BR" to "+55", "IO" to "+246",
        "VG" to "+1-284", "BN" to "+673", "BG" to "+359", "BF" to "+226", "BI" to "+257",
        "KH" to "+855", "CM" to "+237", "CA" to "+1", "CV" to "+238", "KY" to "+1-345",
        "CF" to "+236", "TD" to "+235", "CL" to "+56", "CN" to "+86", "CX" to "+61",
        "CC" to "+61", "CO" to "+57", "KM" to "+269", "CK" to "+682", "CR" to "+506",
        "HR" to "+385", "CU" to "+53", "CW" to "+599", "CY" to "+357", "CZ" to "+420",
        "CD" to "+243", "DK" to "+45", "DJ" to "+253", "DM" to "+1-767", "DO" to "+1-809",
        "DO2" to "+1-829", "DO3" to "+1-849", "EC" to "+593", "EG" to "+20", "SV" to "+503",
        "GQ" to "+240", "ER" to "+291", "EE" to "+372", "ET" to "+251", "FK" to "+500",
        "FO" to "+298", "FJ" to "+679", "FI" to "+358", "FR" to "+33", "GF" to "+594",
        "PF" to "+689", "GA" to "+241", "GM" to "+220", "GE" to "+995", "DE" to "+49",
        "GH" to "+233", "GI" to "+350", "GR" to "+30", "GL" to "+299", "GD" to "+1-473",
        "GP" to "+590", "GU" to "+1-671", "GT" to "+502", "GG" to "+44", "GN" to "+224",
        "GW" to "+245", "GY" to "+592", "HT" to "+509", "HN" to "+504", "HK" to "+852",
        "HU" to "+36", "IS" to "+354", "IN" to "+91", "ID" to "+62", "IR" to "+98",
        "IQ" to "+964", "IE" to "+353", "IM" to "+44", "IL" to "+972", "IT" to "+39",
        "CI" to "+225", "JM" to "+1-876", "JP" to "+81", "JE" to "+44", "JO" to "+962",
        "KZ" to "+7", "KE" to "+254", "KI" to "+686", "XK" to "+383", "KW" to "+965",
        "KG" to "+996", "LA" to "+856", "LV" to "+371", "LB" to "+961", "LS" to "+266",
        "LR" to "+231", "LY" to "+218", "LI" to "+423", "LT" to "+370", "LU" to "+352",
        "MO" to "+853", "MK" to "+389", "MG" to "+261", "MW" to "+265", "MY" to "+60",
        "MV" to "+960", "ML" to "+223", "MT" to "+356", "MH" to "+692", "MQ" to "+596",
        "MR" to "+222", "MU" to "+230", "YT" to "+262", "MX" to "+52", "FM" to "+691",
        "MD" to "+373", "MC" to "+377", "MN" to "+976", "ME" to "+382", "MS" to "+1-664",
        "MA" to "+212", "MZ" to "+258", "MM" to "+95", "NA" to "+264", "NR" to "+674",
        "NP" to "+977", "NL" to "+31", "AN" to "+599", "NC" to "+687", "NZ" to "+64",
        "NI" to "+505", "NE" to "+227", "NG" to "+234", "NU" to "+683", "KP" to "+850",
        "MP" to "+1-670", "NO" to "+47", "OM" to "+968", "PK" to "+92", "PW" to "+680",
        "PS" to "+970", "PA" to "+507", "PG" to "+675", "PY" to "+595", "PE" to "+51",
        "PH" to "+63", "PN" to "+64", "PL" to "+48", "PT" to "+351", "PR" to "+1-787",
        "PR2" to "+1-939", "QA" to "+974", "CG" to "+242", "RE" to "+262", "RO" to "+40",
        "RU" to "+7", "RW" to "+250", "BL" to "+590", "SH" to "+290", "KN" to "+1-869",
        "LC" to "+1-758", "MF" to "+590", "PM" to "+508", "VC" to "+1-784", "WS" to "+685",
        "SM" to "+378", "ST" to "+239", "SA" to "+966", "SN" to "+221", "RS" to "+381",
        "SC" to "+248", "SL" to "+232", "SG" to "+65", "SX" to "+1-721", "SK" to "+421",
        "SI" to "+386", "SB" to "+677", "SO" to "+252", "ZA" to "+27", "KR" to "+82",
        "SS" to "+211", "ES" to "+34", "LK" to "+94", "SD" to "+249", "SR" to "+597",
        "SJ" to "+47", "SZ" to "+268", "SE" to "+46", "CH" to "+41", "SY" to "+963",
        "TW" to "+886", "TJ" to "+992", "TZ" to "+255", "TH" to "+66", "TL" to "+670",
        "TG" to "+228", "TK" to "+690", "TO" to "+676", "TT" to "+1-868", "TN" to "+216",
        "TR" to "+90", "TM" to "+993", "TC" to "+1-649", "TV" to "+688", "VI" to "+1-340",
        "UG" to "+256", "UA" to "+380", "AE" to "+971", "GB" to "+44", "US" to "+1",
        "UY" to "+598", "UZ" to "+998", "VU" to "+678", "VA" to "+379", "VE" to "+58",
        "VN" to "+84", "WF" to "+681", "YE" to "+967", "ZM" to "+260", "ZW" to "+263"
    )

    fun getDefaultCountryPrefix(context: Context): String {
        var countryIso: String? = null
        try {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            if (telephonyManager != null) {
                countryIso = telephonyManager.simCountryIso
                if (countryIso.isNullOrEmpty()) {
                    countryIso = telephonyManager.networkCountryIso
                }
            }
        } catch (e: Exception) {
            // Ignore security or system errors and fallback
        }

        if (countryIso.isNullOrEmpty()) {
            countryIso = Locale.getDefault().country
        }

        return countryCodeMap[countryIso?.uppercase()] ?: "+1" // Default to +1 if fallback fails
    }

    fun formatPhoneNumber(input: String, defaultPrefix: String): String {
        // Clean all non-digit and non-plus characters
        val digitsOnly = input.replace(Regex("[^0-9+]"), "")

        if (digitsOnly.startsWith("+")) {
            return digitsOnly
        }

        // Strip leading trunk zero if it exists (e.g. 03001234567 -> 3001234567)
        val cleanedNumber = if (digitsOnly.startsWith("0")) {
            digitsOnly.substring(1)
        } else {
            digitsOnly
        }

        return defaultPrefix + cleanedNumber
    }
}
