# Kutira Kushala 🏺✨

**Kutira Kushala** is a modern Android marketplace designed to bridge the gap between rural cottage-industry producers and wholesale buyers. The app provides a platform for artisans to showcase their craft, manage their business, and connect directly with potential buyers through a sleek, high-performance interface.

---

## 🚀 Key Features

### 👨‍🎨 For Producers (The Seller Hub)
*   **Digital Storefront**: Create and manage a professional business profile with details like location, production capacity, and specialties.
*   **Product Management**: Easily list products with prices, categories, and high-quality images.
*   **AI-Powered Descriptions**: Integrated with **Google Gemini AI** to automatically generate attractive, market-ready product descriptions.
*   **Media Hosting**: Seamless image uploads to Firebase Storage to showcase craftsmanship.
*   **Order Status**: Toggle business availability (Open/Closed) to manage buyer expectations.

### 🛒 For Buyers (The Discovery Hub)
*   **Artisan Directory**: Browse a curated list of cottage-industry suppliers.
*   **Smart Filtering**: Search and filter by product categories (Textiles, Pottery, Woodwork, etc.) or business location.
*   **Direct Connect**: One-tap communication via Phone or WhatsApp for quick negotiations and orders.
*   **Status Tracking**: Real-time updates on which producers are currently accepting new orders.

---

## 🛠 Tech Stack

*   **UI Framework**: Jetpack Compose (Modern Declarative UI)
*   **Language**: Kotlin & Coroutines
*   **Backend**: 
    *   **Firebase Auth**: Secure email/password authentication.
    *   **Cloud Firestore**: Real-time NoSQL database for business and product data.
    *   **Firebase Storage**: Robust hosting for product imagery.
*   **AI**: Google Generative AI (Gemini 1.5 Flash) for content generation.
*   **Image Loading**: Coil (Async image fetching and caching).
*   **Theme**: Custom "Neon Glassmorphism" design system.

---

## 🎨 Design Philosophy
The app features a **Neon Glassmorphism** aesthetic, utilizing deep dark backgrounds, vibrant neon accents (Blue, Purple, Cyan), and translucent surface cards. This provides a premium feel while maintaining high readability and focus on artisan products.

---

## ⚙️ Firebase Setup

1.  Create a project in the [Firebase Console](https://console.firebase.google.com/).
2.  Add an Android app with package name: `com.kutirakushala.marketplace`.
3.  Download `google-services.json` and place it in the `app/` directory.
4.  Enable **Authentication** (Email/Password), **Firestore**, and **Storage**.
5.  Deploy security rules and indexes using the Firebase CLI:

```powershell
firebase deploy --only firestore:rules,firestore:indexes,storage
```

*Note: The app will display a setup reminder screen if `google-services.json` is missing or Firebase is uninitialized.*

---

## 🔨 Build & Run

Ensure you have the latest Android Studio installed.

```powershell
# Build the debug APK
./gradlew :app:assembleDebug
```

---

## 🔑 AI Configuration
To enable AI descriptions, obtain an API key from [Google AI Studio](https://aistudio.google.com/) and update the `apiKey` field in `MarketplaceRepository` within `MainActivity.kt`.
