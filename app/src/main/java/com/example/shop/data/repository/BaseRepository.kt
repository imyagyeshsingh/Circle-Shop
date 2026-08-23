package com.example.shop.data.repository

import com.google.firebase.firestore.FirebaseFirestore

abstract class BaseRepository {
    protected val db = FirebaseFirestore.getInstance()
}
