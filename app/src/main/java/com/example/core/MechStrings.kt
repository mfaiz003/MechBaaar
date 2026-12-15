package com.example.core

import androidx.compose.runtime.compositionLocalOf

data class AppLanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String
)

val SupportedIndianLanguages: List<AppLanguageOption> = listOf(
    AppLanguageOption("en", "English", "English"),
    AppLanguageOption("hi", "हिन्दी", "Hindi"),
    AppLanguageOption("ur", "اردو", "Urdu"),
    AppLanguageOption("bn", "বাংলা", "Bengali"),
    AppLanguageOption("mr", "मराठी", "Marathi"),
    AppLanguageOption("gu", "ગુજરાતી", "Gujarati"),
    AppLanguageOption("pa", "ਪੰਜਾਬੀ", "Punjabi"),
    AppLanguageOption("ta", "தமிழ்", "Tamil"),
    AppLanguageOption("te", "తెలుగు", "Telugu"),
    AppLanguageOption("kn", "ಕನ್ನಡ", "Kannada"),
    AppLanguageOption("ml", "മലയാളം", "Malayalam"),
    AppLanguageOption("or", "ଓଡ଼ିଆ", "Odia"),
    AppLanguageOption("as", "অসমীয়া", "Assamese")
)

data class MechStrings(
    val languageCode: String,
    val brandName: String = "MECHBAZAAR",
    val tagline: String = "हर मोबाइल मैकेनिक का अपना पार्ट्स बाजार",
    val navHome: String = "Home",
    val navExplore: String = "Explore",
    val navAdd: String = "Sell Part",
    val navMessages: String = "Messages",
    val navAccount: String = "My Account",
    val searchPlaceholder: String = "Search Samsung A52 Display, iPhone 11 Camera...",
    val nearbyProducts: String = "Nearby Parts",
    val popularCategories: String = "Repair Categories",
    val recentlyUploaded: String = "Recently Uploaded",
    val originalDisplays: String = "Original Displays",
    val motherboards: String = "Motherboards",
    val deadPhones: String = "Dead & Used Phones",
    val repairingTools: String = "Repairing Tools",
    val needAPart: String = "Need a Part",
    val postPartRequest: String = "Post Part Request",
    val chatWithSeller: String = "Chat with Seller",
    val contactSeller: String = "Contact Seller",
    val markAsSold: String = "Mark as Sold",
    val reportListing: String = "Report Listing",
    val noPaymentBannerTitle: String = "Direct Mechanic-to-Mechanic Connection",
    val noPaymentBannerBody: String = "MECHBAZAAR does not process online payments, wallets, or commissions. Inspect parts and settle directly with the mechanic.",
    val safetyReminderTitle: String = "Safety Reminder Before Meeting",
    val safetyReminderBody: String = "Meet at a trusted repair market or shop during daytime. Test displays and boards before paying. Never share UPI PINs or OTPs.",
    val sellerClaimsNotice: String = "Seller-Claimed Details (Not Lab-Verified by MECHBAZAAR)",
    val verifiedMechanicBadge: String = "Verified Mechanic",
    val regularMechanicBadge: String = "Mechanic",
    val adminBadge: String = "Admin",
    val signInWithGoogle: String = "Continue with Google",
    val locationRadiusLabel: String = "Search Radius",
    val allIndia: String = "All India",
    val changeLocation: String = "Change Location",
    val refreshLocation: String = "Refresh GPS",
    val emptyListingsTitle: String = "No matching parts found nearby",
    val emptyListingsHint: String = "Try expanding your search radius, switching to All India, or posting a Need a Part request."
)

object MechLocalization {
    fun forLanguage(code: String): MechStrings = when (code) {
        "hi" -> MechStrings(
            languageCode = "hi",
            tagline = "हर मोबाइल मैकेनिक का अपना पार्ट्स बाजार",
            navHome = "होम",
            navExplore = "खोजें",
            navAdd = "पार्ट बेचें",
            navMessages = "चैट",
            navAccount = "अकाउंट",
            searchPlaceholder = "Samsung A52 डिस्प्ले, Redmi मदरबोर्ड खोजें...",
            nearbyProducts = "नज़दीकी पार्ट्स",
            popularCategories = "रिपेयर कैटेगरी",
            recentlyUploaded = "नए अपलोड पार्ट्स",
            originalDisplays = "ओरिजिनल डिस्प्ले",
            motherboards = "मदरबोर्ड",
            deadPhones = "डेड और पुराने फोन",
            repairingTools = "रिपेयरिंग टूल्स",
            needAPart = "पार्ट चाहिए (Need a Part)",
            postPartRequest = "पार्ट रिक्वेस्ट डालें",
            chatWithSeller = "सेलर से चैट करें",
            contactSeller = "सेलर से संपर्क करें",
            markAsSold = "बिक गया (Sold)",
            reportListing = "रिपोर्ट करें",
            noPaymentBannerTitle = "सीधा मैकेनिक-टू-मैकेनिक संपर्क",
            noPaymentBannerBody = "MECHBAZAAR कोई ऑनलाइन पेमेंट या कमीशन नहीं लेता। पार्ट जांच कर सीधे आपस में सौदा करें।",
            safetyReminderTitle = "मिलने से पहले सुरक्षा निर्देश",
            safetyReminderBody = "दिन में दुकान या भरोसेमंद मार्केट में मिलें। भुगतान से पहले डिस्प्ले/बोर्ड टेस्ट करें। कभी UPI पिन या OTP न बताएं।",
            sellerClaimsNotice = "सेलर द्वारा दी गई जानकारी (MECHBAZAAR द्वारा टेस्ट नहीं)",
            verifiedMechanicBadge = "वेरिफाइड मैकेनिक",
            regularMechanicBadge = "मैकेनिक",
            adminBadge = "एडमिन",
            signInWithGoogle = "Google से साइन इन करें",
            locationRadiusLabel = "दूरी चुनें",
            allIndia = "पूरा भारत",
            changeLocation = "लोकेशन बदलें",
            refreshLocation = "GPS रिफ्रेश",
            emptyListingsTitle = "नज़दीक कोई पार्ट नहीं मिला",
            emptyListingsHint = "दूरी बढ़ाएं, पूरा भारत चुनें, या 'पार्ट चाहिए' रिक्वेस्ट पोस्ट करें।"
        )
        "ur" -> MechStrings(
            languageCode = "ur",
            tagline = "ہر موبائل مکینک کا اپنا پارٹس بازار",
            navHome = "ہوم",
            navExplore = "تلاش",
            navAdd = "پارٹ بیچیں",
            navMessages = "پیغامات",
            navAccount = "اکاؤنٹ",
            searchPlaceholder = "ڈسپلے، مدر بورڈ، کیمرہ تلاش کریں...",
            nearbyProducts = "قریبی پارٹس",
            popularCategories = "مرمت کی اقسام",
            recentlyUploaded = "تازہ اپ لوڈ",
            originalDisplays = "اوریجنل ڈسپلے",
            motherboards = "مدر بورڈ",
            deadPhones = "ڈیڈ اور پرانے فون",
            repairingTools = "ریپیئرنگ ٹولز",
            needAPart = "پارٹ چاہیے",
            postPartRequest = "پارٹ ریکویسٹ پوسٹ کریں",
            chatWithSeller = "سیلر سے چیٹ کریں",
            contactSeller = "سیلر سے رابطہ کریں",
            markAsSold = "فروخت ہو گیا",
            reportListing = "رپورٹ کریں",
            signInWithGoogle = "گوگل کے ساتھ سائن ان کریں",
            allIndia = "پورا بھارت"
        )
        "bn" -> MechStrings(
            languageCode = "bn",
            tagline = "প্রতিটি মোবাইল মেকানিকের নিজস্ব পার্টস বাজার",
            navHome = "হোম",
            navExplore = "খুঁজুন",
            navAdd = "পার্ট বিক্রি",
            navMessages = "চ্যাট",
            navAccount = "অ্যাকাউন্ট",
            nearbyProducts = "কাছাকাছি পার্টস",
            popularCategories = "ক্যাটাগরি",
            needAPart = "পার্ট প্রয়োজন",
            chatWithSeller = "সেলারের সাথে চ্যাট",
            allIndia = "সারা ভারত"
        )
        "mr" -> MechStrings(
            languageCode = "mr",
            tagline = "प्रत्येक मोबाईल मेकॅनिकचा स्वतःचा पार्ट्स बाजार",
            navHome = "होम",
            navExplore = "शोधा",
            navAdd = "पार्ट विका",
            navMessages = "चॅट",
            navAccount = "खाते",
            nearbyProducts = "जवळचे पार्ट्स",
            popularCategories = "रिपेअर प्रकार",
            needAPart = "पार्ट हवा आहे",
            chatWithSeller = "विक्रेत्याशी चॅट करा",
            allIndia = "संपूर्ण भारत"
        )
        "gu" -> MechStrings(
            languageCode = "gu",
            tagline = "દરેક મોબાઇલ મિકેનિકનું પોતાનું પાર્ટ્સ બજાર",
            navHome = "હોમ",
            navExplore = "શોધો",
            navAdd = "પાર્ટ વેચો",
            navMessages = "ચેટ",
            navAccount = "એકાઉન્ટ",
            nearbyProducts = "નજીકના પાર્ટ્સ",
            needAPart = "પાર્ટ જોઈએ છે",
            chatWithSeller = "સેલર સાથે ચેટ કરો",
            allIndia = "સમગ્ર ભારત"
        )
        "pa" -> MechStrings(
            languageCode = "pa",
            tagline = "ਹਰ ਮੋਬਾਈਲ ਮਕੈਨਿਕ ਦਾ ਆਪਣਾ ਪਾਰਟਸ ਬਾਜ਼ਾਰ",
            navHome = "ਹੋਮ",
            navExplore = "ਖੋਜੋ",
            navAdd = "ਪਾਰਟ ਵੇਚੋ",
            navMessages = "ਚੈਟ",
            navAccount = "ਖਾਤਾ",
            nearbyProducts = "ਨੇੜਲੇ ਪਾਰਟਸ",
            needAPart = "ਪਾਰਟ ਚਾਹੀਦਾ ਹੈ",
            chatWithSeller = "ਵਿਕਰੇਤਾ ਨਾਲ ਚੈਟ ਕਰੋ",
            allIndia = "ਪੂਰਾ ਭਾਰਤ"
        )
        "ta" -> MechStrings(
            languageCode = "ta",
            tagline = "ஒவ்வொரு மொபைல் மெக்கானிக்கின் சொந்த பார்ட்ஸ் சந்தை",
            navHome = "முகப்பு",
            navExplore = "தேடு",
            navAdd = "விற்பனை",
            navMessages = "அரட்டை",
            navAccount = "கணக்கு",
            nearbyProducts = "அருகிலுள்ள பாகங்கள்",
            needAPart = "பாகம் தேவை",
            chatWithSeller = "விற்பனையாளருடன் அரட்டை",
            allIndia = "இந்தியா முழுவதும்"
        )
        "te" -> MechStrings(
            languageCode = "te",
            tagline = "ప్రతి మొబైల్ మెకానిక్ సొంత పార్ట్స్ బజార్",
            navHome = "హోమ్",
            navExplore = "వెతకండి",
            navAdd = "అమ్మండి",
            navMessages = "చాట్",
            navAccount = "ఖాతా",
            nearbyProducts = "సమీపంలోని పార్ట్స్",
            needAPart = "పార్ట్ కావాలి",
            chatWithSeller = "సెల్లర్‌తో చాట్ చేయండి",
            allIndia = "భారతదేశం అంతటా"
        )
        "kn" -> MechStrings(
            languageCode = "kn",
            tagline = "ಪ್ರತಿ ಮೊಬೈಲ್ ಮೆಕ್ಯಾನಿಕ್‌ನ ಸ್ವಂತ ಪಾರ್ಟ್ಸ್ ಬಜಾರ್",
            navHome = "ಹೋಮ್",
            navExplore = "ಹುಡುಕಿ",
            navAdd = "ಮಾರಾಟ",
            navMessages = "ಚಾಟ್",
            navAccount = "ಖಾತೆ",
            nearbyProducts = "ಸಮೀಪದ ಭಾಗಗಳು",
            needAPart = "ಭಾಗ ಬೇಕಾಗಿದೆ",
            chatWithSeller = "ಮಾರಾಟಗಾರರೊಂದಿಗೆ ಚಾಟ್",
            allIndia = "ಭಾರತದಾದ್ಯಂತ"
        )
        "ml" -> MechStrings(
            languageCode = "ml",
            tagline = "ഓരോ മൊബൈൽ മെക്കാനിക്കിന്റെയും സ്വന്തം പാർട്സ് ബസാർ",
            navHome = "ഹോം",
            navExplore = "തിരയുക",
            navAdd = "വിൽക്കുക",
            navMessages = "ചാറ്റ്",
            navAccount = "അക്കൗണ്ട്",
            nearbyProducts = "സമീപമുള്ള ഭാഗങ്ങൾ",
            needAPart = "ഭാഗം ആവശ്യമുണ്ട്",
            chatWithSeller = "വിൽപ്പനക്കാരനുമായി ചാറ്റ്",
            allIndia = "ഇന്ത്യ മുഴുവൻ"
        )
        "or" -> MechStrings(
            languageCode = "or",
            tagline = "ପ୍ରତ୍ୟେକ ମୋବାଇଲ୍ ମେକାନିକଙ୍କ ନିଜସ୍ୱ ପାର୍ଟସ୍ ବଜାର",
            navHome = "ହୋମ୍",
            navExplore = "ଖୋଜନ୍ତୁ",
            navAdd = "ବିକ୍ରି",
            navMessages = "ଚାଟ୍",
            navAccount = "ଆକାଉଣ୍ଟ",
            nearbyProducts = "ନିକଟସ୍ଥ ପାର୍ଟସ୍",
            needAPart = "ପାର୍ଟ ଦରକାର",
            allIndia = "ସମଗ୍ର ଭାରତ"
        )
        "as" -> MechStrings(
            languageCode = "as",
            tagline = "প্ৰতিজন মোবাইল মেকানিকৰ নিজা পাৰ্টছ বজাৰ",
            navHome = "হোম",
            navExplore = "সন্ধান",
            navAdd = "বিক্ৰী",
            navMessages = "চেট",
            navAccount = "একাউণ্ট",
            nearbyProducts = "ওচৰৰ পাৰ্টছ",
            needAPart = "পাৰ্ট লাগে",
            allIndia = "সমগ্ৰ ভাৰত"
        )
        else -> MechStrings(languageCode = "en")
    }
}

val LocalMechStrings = compositionLocalOf { MechLocalization.forLanguage("en") }
