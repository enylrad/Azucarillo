package es.enylrad.azucarillo.core.sync.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/** The Firebase project sharing talks to: anonymous sign-in and the Firestore database. */
internal class SyncBackend(val auth: FirebaseAuth, val db: FirebaseFirestore)
