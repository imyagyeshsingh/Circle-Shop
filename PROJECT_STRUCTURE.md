# Shop9 Refactored Project Structure

## Overview
This document outlines the modular architecture of the refactored Shop9 Android application. The codebase has been organized into logical modules for better maintainability, readability, and scalability.

## Directory Structure

```
shop9_refactored/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/example/shop/
│   │       │   ├── MainActivity.kt                    # App entry point & navigation
│   │       │   │
│   │       │   ├── model/                             # Data models
│   │       │   │   └── Models.kt                      # ShopProfile, FootwearProduct, CartItem
│   │       │   │
│   │       │   ├── data/                              # Static data & constants
│   │       │   │   └── IndiaData.kt                   # India states and districts mapping
│   │       │   │
│   │       │   ├── ui/
│   │       │   │   ├── components/                    # Reusable UI components
│   │       │   │   │   ├── VideoPlayer.kt            # ExoPlayer video player component
│   │       │   │   │   └── MarketplaceProductCard.kt # Product card for marketplace
│   │       │   │   │
│   │       │   │   ├── screens/                       # Screen-specific UI
│   │       │   │   │   ├── auth/                      # Authentication screens
│   │       │   │   │   │   ├── SignInScreen.kt       # User login
│   │       │   │   │   │   ├── SignUpScreen.kt       # User registration
│   │       │   │   │   │   └── ForgotPasswordDialog.kt # Password recovery
│   │       │   │   │   │
│   │       │   │   │   ├── onboarding/               # Retailer onboarding
│   │       │   │   │   │   └── ShopOnboardingScreen.kt # Shop profile setup
│   │       │   │   │   │
│   │       │   │   │   ├── retailer/                 # Retailer dashboard
│   │       │   │   │   │   ├── RetailerProductListingScreen.kt # Product management
│   │       │   │   │   │   └── AddProductScreen.kt   # Add new product
│   │       │   │   │   │
│   │       │   │   │   └── customer/                 # Customer marketplace
│   │       │   │   │       ├── CustomerStoreScreen.kt # Main marketplace
│   │       │   │   │       ├── ProductDetailScreen.kt # Product details view
│   │       │   │   │       ├── LocationSelectionDialog.kt # Location filter
│   │       │   │   │       └── MarketplaceProductCard.kt # Product card
│   │       │   │   │
│   │       │   │   └── theme/                        # Theme & styling
│   │       │   │       ├── Color.kt                  # Color palette
│   │       │   │       ├── Theme.kt                  # Material 3 theme
│   │       │   │       └── Type.kt                   # Typography
│   │       │   │
│   │       │   └── ...
│   │       │
│   │       ├── res/                                  # Resources (images, strings, etc.)
│   │       └── AndroidManifest.xml
│   │
│   ├── build.gradle.kts                              # App-level dependencies
│   ├── google-services.json                          # Firebase configuration
│   └── ...
│
├── build.gradle.kts                                  # Project-level build config
├── settings.gradle.kts                               # Gradle settings
├── gradle.properties                                 # Gradle properties
├── gradlew & gradlew.bat                             # Gradle wrapper
└── local.properties                                  # Local build properties
```

## Module Breakdown

### 1. **model/** - Data Models
Contains all data classes used throughout the application.

- **ShopProfile**: Retailer shop information (name, address, location, contact, GST, etc.)
- **FootwearProduct**: Product details (name, price, brand, specifications, media URLs, etc.)
- **CartItem**: Shopping cart item with product, selected size, and quantity

### 2. **data/** - Static Data & Constants
Centralized location for static data and configuration.

- **IndiaData.kt**: Complete mapping of Indian states to districts for location selection

### 3. **ui/components/** - Reusable Components
Standalone, reusable UI components used across multiple screens.

- **VideoPlayer.kt**: ExoPlayer-based video player for product videos
- **MarketplaceProductCard.kt**: Reusable product card component for marketplace grid

### 4. **ui/screens/auth/** - Authentication
User authentication and account management screens.

- **SignInScreen.kt**: Login with mobile number and password
- **SignUpScreen.kt**: Registration with user type selection (Retailer/Customer)
- **ForgotPasswordDialog.kt**: Password reset with DOB verification

### 5. **ui/screens/onboarding/** - Retailer Onboarding
Retailer profile setup and shop registration.

- **ShopOnboardingScreen.kt**: Comprehensive shop profile form with state/district selection

### 6. **ui/screens/retailer/** - Retailer Dashboard
Product management for retailers.

- **RetailerProductListingScreen.kt**: Display and manage retailer's products
- **AddProductScreen.kt**: Form to add new products with images, videos, and specifications

### 7. **ui/screens/customer/** - Customer Marketplace
Customer shopping experience.

- **CustomerStoreScreen.kt**: Main marketplace with search, filters, and cart
- **ProductDetailScreen.kt**: Detailed product view with specifications, media gallery, and size selection
- **LocationSelectionDialog.kt**: Location-based filtering (state → district)
- **MarketplaceProductCard.kt**: Product card component (can be moved to components/)

### 8. **ui/theme/** - Design System
Material Design 3 theme and styling.

- **Color.kt**: Color palette definition
- **Theme.kt**: Theme composition and customization
- **Type.kt**: Typography styles

### 9. **MainActivity.kt** - App Entry Point
Navigation hub that manages screen transitions and state.

## Key Features

### Architecture Benefits

1. **Separation of Concerns**: Each module has a single responsibility
2. **Reusability**: Components can be easily reused across screens
3. **Maintainability**: Changes are localized to specific modules
4. **Testability**: Individual components can be tested in isolation
5. **Scalability**: New features can be added without affecting existing code

### Navigation Flow

```
SignIn/SignUp
    ↓
Retailer Path: Onboarding → Retailer Dashboard (Add/Manage Products)
Customer Path: Customer Store (Browse, Search, Filter, Add to Cart)
```

### Data Flow

- **Firebase Firestore** for backend storage
- **Real-time listeners** for product updates
- **Local state management** using Compose state

## File Organization Benefits

### Before (Single File)
- 1,300+ lines in OnboardingScreens.kt
- Difficult to locate specific functionality
- Hard to test individual components
- Gemini couldn't read the entire file

### After (Modular Structure)
- Each file: 100-400 lines (optimal for readability)
- Clear file naming and organization
- Easy to navigate and understand
- Each component can be independently debugged
- Gemini can easily process each file

## Development Guidelines

### Adding New Features

1. **New Screen**: Create a new file in `ui/screens/{feature}/`
2. **New Component**: Create a new file in `ui/components/`
3. **New Data Model**: Add to `model/Models.kt`
4. **New Static Data**: Add to `data/IndiaData.kt` or create new file

### Naming Conventions

- **Screens**: `{FeatureName}Screen.kt` (e.g., `SignInScreen.kt`)
- **Components**: `{ComponentName}.kt` (e.g., `VideoPlayer.kt`)
- **Models**: Descriptive class names in `Models.kt`
- **Packages**: Lowercase, descriptive names

### Import Organization

```kotlin
// Standard library imports
import android.os.Bundle

// AndroidX imports
import androidx.compose.foundation.layout.*

// Third-party imports
import com.google.firebase.firestore.FirebaseFirestore

// Project imports
import com.example.shop.model.ShopProfile
import com.example.shop.ui.components.VideoPlayer
```

## Future Enhancements

1. **ViewModel Integration**: Add MVVM architecture with ViewModels
2. **Repository Pattern**: Centralize Firebase operations
3. **Dependency Injection**: Use Hilt for DI
4. **Unit Tests**: Add test files for each module
5. **Navigation Component**: Use Jetpack Navigation for advanced routing
6. **Database Caching**: Local Room database for offline support

## Building & Running

```bash
# Build the project
./gradlew build

# Run on emulator
./gradlew installDebug

# Run tests
./gradlew test
```

## Troubleshooting

### Import Errors
- Ensure all imports are correctly referencing the new package structure
- Run `./gradlew clean` and rebuild

### Firebase Issues
- Verify `google-services.json` is in the `app/` directory
- Check Firebase project configuration

### Compilation Errors
- Check that all dependencies in `build.gradle.kts` are correct
- Ensure Kotlin version compatibility

## Contact & Support

For questions about the project structure or refactoring, refer to individual file documentation and inline comments.
