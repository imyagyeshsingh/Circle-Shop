# Shop9 - Refactored Modular Architecture

A modern Android e-commerce application built with **Jetpack Compose** and **Firebase**, featuring a clean, modular architecture for easy maintenance and scalability.

## 🎯 What's New in This Refactored Version

### Before
- **Single large file** (OnboardingScreens.kt: 1,300+ lines)
- Difficult to navigate and understand
- Hard to debug and test
- Gemini couldn't read the entire file

### After
- **Modular structure** with clear separation of concerns
- Each file: 100-400 lines (optimal for readability)
- Easy to locate, debug, and extend features
- Gemini can easily process and help with each module
- Better code organization and reusability

## 📁 Project Structure

```
app/src/main/java/com/example/shop/
├── model/                    # Data models
├── data/                     # Static data & constants
├── ui/
│   ├── components/          # Reusable UI components
│   ├── screens/
│   │   ├── auth/           # Authentication screens
│   │   ├── onboarding/     # Retailer onboarding
│   │   ├── retailer/       # Retailer dashboard
│   │   └── customer/       # Customer marketplace
│   └── theme/              # Design system
└── MainActivity.kt          # App entry point
```

## 🚀 Quick Start

### Prerequisites
- Android Studio (latest)
- JDK 11 or higher
- Firebase project setup
- `google-services.json` in the `app/` directory

### Build & Run

```bash
# Clone/Extract the project
cd shop9_refactored

# Build the project
./gradlew build

# Run on emulator
./gradlew installDebug

# Or use Android Studio
# File → Open → Select project folder
```

## 🏗️ Architecture Overview

### Layered Structure

```
┌─────────────────────────────────┐
│   UI Layer (Screens)            │
│  ├── Auth Screens               │
│  ├── Retailer Screens           │
│  └── Customer Screens           │
├─────────────────────────────────┤
│   Components Layer              │
│  ├── VideoPlayer                │
│  └── ProductCard                │
├─────────────────────────────────┤
│   Data Layer                    │
│  ├── Models                     │
│  ├── Static Data                │
│  └── Firebase Firestore         │
└─────────────────────────────────┘
```

### Key Components

#### 1. **Models** (`model/Models.kt`)
```kotlin
data class ShopProfile(...)      // Retailer information
data class FootwearProduct(...)  // Product details
data class CartItem(...)         // Shopping cart item
```

#### 2. **Authentication** (`ui/screens/auth/`)
- Sign In with mobile + password
- Sign Up with user type selection
- Password recovery with DOB verification

#### 3. **Retailer Dashboard** (`ui/screens/retailer/`)
- Product listing and management
- Add new products with images/videos
- Delete products

#### 4. **Customer Marketplace** (`ui/screens/customer/`)
- Browse products with search
- Filter by location (state → district)
- Product details with media gallery
- Shopping cart management

#### 5. **Reusable Components** (`ui/components/`)
- `VideoPlayer`: ExoPlayer-based video playback
- `MarketplaceProductCard`: Product card UI

## 📚 File Guide

### Easy Navigation

| File | Purpose | Lines |
|------|---------|-------|
| `MainActivity.kt` | App navigation & state management | ~120 |
| `Models.kt` | Data classes | ~50 |
| `IndiaData.kt` | State/district mapping | ~80 |
| `SignInScreen.kt` | Login UI | ~180 |
| `SignUpScreen.kt` | Registration UI | ~200 |
| `ShopOnboardingScreen.kt` | Retailer setup | ~150 |
| `CustomerStoreScreen.kt` | Marketplace UI | ~200 |
| `ProductDetailScreen.kt` | Product details | ~250 |
| `RetailerProductListingScreen.kt` | Product management | ~100 |
| `AddProductScreen.kt` | Add product form | ~120 |

## 🔧 Common Tasks

### Adding a New Screen

1. Create a new file in `ui/screens/{feature}/`
2. Define the `@Composable` function
3. Add navigation logic to `MainActivity.kt`

Example:
```kotlin
// ui/screens/customer/WishlistScreen.kt
@Composable
fun WishlistScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    // Your UI here
}
```

### Adding a New Component

1. Create a new file in `ui/components/`
2. Define the `@Composable` function
3. Import and use in screens

Example:
```kotlin
// ui/components/RatingBar.kt
@Composable
fun RatingBar(rating: Float, modifier: Modifier = Modifier) {
    // Your UI here
}
```

### Adding a New Data Model

1. Add to `model/Models.kt`
2. Use in screens and components

Example:
```kotlin
data class Review(
    val userId: String,
    val rating: Float,
    val comment: String
)
```

## 🔌 Firebase Integration

### Collections
- `users`: User accounts (mobile, password, DOB, userType)
- `shops`: Retailer shop profiles
- `products`: Product listings

### Real-time Updates
The app uses Firestore snapshot listeners for real-time data synchronization:

```kotlin
db.collection("products")
    .orderBy("timestamp", Query.Direction.DESCENDING)
    .addSnapshotListener { snapshot, _ ->
        // Update UI with new data
    }
```

## 🎨 Design System

### Colors
- Primary: Material Design 3 primary color
- Secondary: Material Design 3 secondary color
- Error: Material Design 3 error color

### Typography
- Headline: Large, bold titles
- Title: Medium, semi-bold headings
- Body: Regular text content
- Label: Small, secondary text

See `ui/theme/` for complete design system.

## 🧪 Testing

### Unit Tests
```bash
./gradlew test
```

### Instrumented Tests
```bash
./gradlew connectedAndroidTest
```

## 📦 Dependencies

Key libraries used:
- **Jetpack Compose**: UI framework
- **Firebase Firestore**: Backend database
- **ExoPlayer**: Video playback
- **Coil**: Image loading
- **Material Design 3**: UI components

See `app/build.gradle.kts` for complete dependency list.

## 🐛 Debugging Tips

### Logcat Filtering
```bash
# View only app logs
adb logcat | grep "com.example.shop"

# View Firebase logs
adb logcat | grep "Firebase"
```

### Common Issues

**Issue**: Firebase not initializing
- **Solution**: Ensure `google-services.json` is in `app/` directory

**Issue**: Compose recomposition issues
- **Solution**: Check for mutable state leaks and use `remember` correctly

**Issue**: Firestore queries returning empty
- **Solution**: Verify Firestore rules and data structure

## 📖 Documentation

- **PROJECT_STRUCTURE.md**: Detailed architecture documentation
- **Individual file comments**: Inline documentation in each file
- **Compose documentation**: https://developer.android.com/jetpack/compose

## 🚀 Future Enhancements

- [ ] MVVM architecture with ViewModels
- [ ] Repository pattern for data access
- [ ] Dependency injection with Hilt
- [ ] Unit and integration tests
- [ ] Jetpack Navigation for advanced routing
- [ ] Room database for offline support
- [ ] Payment gateway integration
- [ ] Order tracking system
- [ ] User reviews and ratings
- [ ] Wishlist functionality

## 📝 Code Style

### Naming Conventions
- **Screens**: `{FeatureName}Screen.kt`
- **Components**: `{ComponentName}.kt`
- **Models**: Descriptive class names
- **Functions**: camelCase
- **Constants**: UPPER_SNAKE_CASE

### Formatting
- **Indentation**: 4 spaces
- **Line length**: Max 120 characters
- **Imports**: Organized and sorted

## 🤝 Contributing

When adding new features:
1. Follow the existing file structure
2. Keep files under 400 lines
3. Add inline comments for complex logic
4. Update documentation
5. Test thoroughly

## 📞 Support

For issues or questions:
1. Check the PROJECT_STRUCTURE.md
2. Review inline comments in relevant files
3. Check Compose and Firebase documentation
4. Debug using Logcat and Android Studio tools

## 📄 License

This project is part of the Shop9 application.

---

**Happy Coding! 🎉**

The modular structure makes it easy to:
- ✅ Read and understand code
- ✅ Add new features
- ✅ Debug issues
- ✅ Test components
- ✅ Collaborate with team members
- ✅ Scale the application
