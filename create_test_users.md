# Create Test Users for KadePluse App

Since the app now uses Firebase Authentication, you need to create test users through Firebase Console.

## Method 1: Firebase Console (Recommended)

### Step 1: Go to Authentication
1. Open Firebase Console: https://console.firebase.google.com/
2. Select your `kadepluse-app` project
3. Click "Authentication" in the left sidebar
4. Go to "Users" tab
5. Click "Add user"

### Step 2: Create Test Users

**Customer User:**
- Email: `customer@test.com`
- Password: `123456`
- After creating, note the UID

**Business Owner User:**
- Email: `business@test.com`
- Password: `123456`
- After creating, note the UID

**Delivery Agent User:**
- Email: `delivery@test.com`
- Password: `123456`
- After creating, note the UID

### Step 3: Add User Data to Firestore

1. Go to "Firestore Database" in Firebase Console
2. Create separate collections for each role:

**For Customer Document:**
- Collection ID: `customers`
- Document ID: Customer's UID

**For Business Owner Document:**
- Collection ID: `business_owners`  
- Document ID: Business Owner's UID

**For Delivery Agent Document:**
- Collection ID: `delivery_agents`
- Document ID: Delivery Agent's UID

**Customer Document Structure:**
```json
{
  "email": "customer@test.com",
  "fullName": "John Customer",
  "role": "CUSTOMER",
  "phoneNumber": "+1234567890",
  "createdAt": "2025-01-13T10:00:00Z"
}
```

**Business Owner Document Structure:**
```json
{
  "email": "business@test.com",
  "fullName": "Jane Business",
  "role": "BUSINESS_OWNER",
  "phoneNumber": "+1234567891",
  "restaurantName": "Jane's Restaurant",
  "createdAt": "2025-01-13T10:00:00Z"
}
```

**Delivery Agent Document Structure:**
```json
{
  "email": "delivery@test.com",
  "fullName": "Mike Delivery",
  "role": "DELIVERY_AGENT",
  "phoneNumber": "+1234567892",
  "vehicleType": "BIKE",
  "createdAt": "2025-01-13T10:00:00Z"
}
```

## Test Login Credentials

After setup, you can login with:
- **Customer**: customer@test.com / 123456
- **Business Owner**: business@test.com / 123456  
- **Delivery Agent**: delivery@test.com / 123456

## Method 2: Using the SignUp Screen (Now Available!)

The SignUpActivity has been updated to work with Firebase! You can now:

1. Open the KadePluse app
2. Go to the SignUp screen 
3. Select a role (Customer, Business Owner, or Delivery Agent)
4. Fill in the required information
5. Create an account directly through the app

**Features:**
- ✅ Firebase Authentication integration
- ✅ Automatic Firestore document creation
- ✅ Role-specific forms with appropriate fields
- ✅ Email validation and password confirmation
- ✅ Automatic navigation to the correct dashboard based on role

**Customer Form Fields:**
- Full Name, Email, Phone, Password, Delivery Address

**Business Owner Form Fields:**  
- Full Name, Email, Phone, Password, Business Name, Business Address, Business Type, Business License, Tax ID

**Delivery Agent Form Fields:**
- Full Name, Email, Phone, Password, Vehicle Type, License Number, Emergency Contact, Current Address

All new users created through the SignUp screen will automatically have their data saved to the appropriate collection based on their role:

- **Customers** → `customers` collection
- **Business Owners** → `business_owners` collection  
- **Delivery Agents** → `delivery_agents` collection

Each user will have their role-specific data structure and be organized properly in Firebase.
