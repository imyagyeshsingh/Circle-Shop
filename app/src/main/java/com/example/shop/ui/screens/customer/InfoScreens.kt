package com.example.shop.ui.screens.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun FAQScreen(onBack: () -> Unit) {
    InfoScreen(title = "FAQs", onBack = onBack) {
        FAQItem("How do I place an order?", "Simply browse through our products, select your size, and add the item to your cart. Once you're ready, proceed to checkout and enter your delivery details.")
        FAQItem("What are the delivery charges?", "We offer FREE delivery for all orders above ₹500. For orders below this amount, a small convenience fee of ₹40 is applied.")
        FAQItem("How long does delivery take?", "Since we work with local retailers, most orders are delivered within 24-48 hours within the same city.")
        FAQItem("What payment methods are supported?", "We currently support Cash on Delivery (COD), UPI, and all major Credit/Debit cards.")
        FAQItem("How can I track my order?", "You can check the current status of your order in the 'My Orders' section under the Account tab.")
        FAQItem("What is your return policy?", "Items can be returned within 7 days of delivery if they are in their original condition. Please reach out to our support team for assistance.")
        FAQItem("Is my personal data safe?", "Absolutely. we use Firebase's secure authentication and encrypted databases to ensure your information is always protected.")
    }
}

@Composable
fun TermsScreen(onBack: () -> Unit) {
    InfoScreen(title = "Terms & Conditions", onBack = onBack) {
        Text("Effective Date: October 20, 2023", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        
        TermSection("1. Agreement to Terms", "By accessing or using Circle Shop, you agree to be bound by these Terms and Conditions. If you disagree with any part, you may not access the service.")
        
        TermSection("2. Account Responsibility", "You are responsible for safeguarding the password used to access your account and for any activities or actions under your password.")
        
        TermSection("3. Product Availability", "We attempt to be as accurate as possible. However, we do not warrant that product descriptions or other content are 100% accurate, complete, or reliable.")
        
        TermSection("4. Pricing and Payments", "Circle Shop reserves the right to change prices at any time. Payments are processed securely through our authorized partners.")
        
        TermSection("5. Shipping Policy", "Delivery is fulfilled by local retailers. Circle Shop acts as a marketplace platform and facilitates the connection between you and the seller.")
        
        TermSection("6. Intellectual Property", "The service and its original content, features, and functionality are and will remain the exclusive property of Circle Shop.")
        
        TermSection("7. Termination", "We may terminate or suspend your account immediately, without prior notice or liability, for any reason whatsoever, including without limitation if you breach the Terms.")
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    InfoScreen(title = "Privacy Policy", onBack = onBack) {
        Text("Last Updated: October 20, 2023", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        
        TermSection("1. Information We Collect", "We collect information you provide directly to us, such as when you create an account (mobile number, DOB) and when you place an order (delivery address).")
        
        TermSection("2. How We Use Your Information", "We use the information we collect to provide, maintain, and improve our services, process your transactions, and send you technical notices.")
        
        TermSection("3. Data Sharing", "We do not sell your personal data. We share your delivery information with local retailers only to fulfill your orders.")
        
        TermSection("4. Data Security", "We take reasonable measures to help protect information about you from loss, theft, misuse, and unauthorized access.")
        
        TermSection("5. Your Choices", "You may update your account information at any time by logging into your account. You can also request account deletion through our help center.")
        
        TermSection("6. Cookies and Local Storage", "We use local storage to remember your preferences, such as your theme selection and login session, to provide a seamless experience.")
        
        TermSection("7. Changes to Policy", "We may change this Privacy Policy from time to time. If we make changes, we will notify you by revising the date at the top of the policy.")
    }
}

@Composable
private fun FAQItem(question: String, answer: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = question, 
                style = MaterialTheme.typography.titleMedium, 
                fontWeight = FontWeight.Bold, 
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = answer, 
                style = MaterialTheme.typography.bodyMedium, 
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TermSection(title: String, content: String) {
    Column(modifier = Modifier.padding(bottom = 20.dp)) {
        Text(
            text = title, 
            style = MaterialTheme.typography.titleSmall, 
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = content, 
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 20.sp
        )
    }
}
