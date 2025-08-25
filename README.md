# KadePluse - Food Delivery App with Firebase Backend

## Firebase Setup Instructions

### Step 1: Create Firebase Project
1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click "Add project"
3. Enter project name: `kadepluse-app`
4. Enable Google Analytics (optional)
5. Create project

### Step 2: Add Android App to Firebase
1. In Firebase Console, click "Add app" and select Android
2. Enter package name: `com.example.kadepluse`
3. Enter app nickname: `KadePluse`
4. Download `google-services.json`
5. Replace the placeholder `google-services.json` in `app/` folder with your downloaded file

### Step 3: Enable Firebase Services

#### Authentication
1. Go to Authentication → Sign-in method
2. Enable Email/Password authentication
3. Optionally enable other providers (Google, Phone, etc.)

#### Firestore Database
1. Go to Firestore Database
2. Click "Create database"
3. Choose "Start in test mode" (for development)
4. Select closest location
5. Create database

#### Storage
1. Go to Storage
2. Click "Get started"
3. Choose "Start in test mode"
4. Select same location as Firestore

### Step 4: Security Rules (For Production)

#### Firestore Rules
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users can read/write their own data
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Restaurants - owners can manage their restaurants
    match /restaurants/{restaurantId} {
      allow read: if true; // Anyone can read restaurant info
      allow write: if request.auth != null && 
                   request.auth.uid == resource.data.ownerId;
    }
    
    // Products - restaurant owners can manage their products
    match /products/{productId} {
      allow read: if true; // Anyone can read products
      allow write: if request.auth != null && 
                   request.auth.uid in get(/databases/$(database)/documents/restaurants/$(resource.data.restaurantId)).data.ownerId;
    }
    
    // Orders - customers and restaurant owners can read relevant orders
    match /orders/{orderId} {
      allow read, write: if request.auth != null && 
                        (request.auth.uid == resource.data.customerId ||
                         request.auth.uid == resource.data.deliveryAgentId ||
                         request.auth.uid in get(/databases/$(database)/documents/restaurants/$(resource.data.restaurantId)).data.ownerId);
    }
  }
}
```

#### Storage Rules
```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /{allPaths=**} {
      allow read: if true;
      allow write: if request.auth != null;
    }
  }
}
```

## Firebase Features Used

### Free Tier Limits (Spark Plan)
- **Firestore**: 1 GiB storage, 50K reads/day, 20K writes/day
- **Storage**: 1 GB storage, 1 GB/day downloads
- **Authentication**: Unlimited users
- **Cloud Functions**: 125K invocations/month (if used later)

### Data Structure

#### Collections:
1. **users** - User profiles (customers, business owners, delivery agents)
2. **restaurants** - Restaurant information
3. **products** - Food items/products
4. **orders** - Order management

#### User Roles:
- **CUSTOMER**: Browse restaurants, place orders
- **BUSINESS_OWNER**: Manage restaurant and products
- **DELIVERY_AGENT**: Accept and deliver orders

## Getting Started

### Prerequisites
- Android Studio
- Firebase account
- Minimum SDK 29

### Setup
1. Clone the repository
2. Follow Firebase setup instructions above
3. Replace `google-services.json` with your actual file
4. Build and run the app

### Build the Project
```bash
./gradlew assembleDebug
```

### Test Firebase Connection
After setup, the app will automatically connect to Firebase when you:
1. Register a new user
2. Sign in with existing credentials
3. View restaurants and products

## Next Steps for Development

1. **Authentication Integration**: Update LoginActivity to use Firebase Auth
2. **Data Integration**: Replace static data with Firebase calls
3. **Real-time Updates**: Use Firestore listeners for live updates
4. **Image Upload**: Implement image upload for restaurants and products
5. **Push Notifications**: Add Firebase Cloud Messaging
6. **Analytics**: Track user behavior with Firebase Analytics

## Dependencies Added

- Firebase BOM (Bill of Materials)
- Firebase Authentication
- Firebase Firestore
- Firebase Storage
- Firebase Analytics

All Firebase libraries are managed by the BOM to ensure compatibility.
