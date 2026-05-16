package com.example.gmapdemo

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.navigation.NavigationView
import androidx.navigation.findNavController
import androidx.appcompat.app.AppCompatActivity
import com.example.gmapdemo.databinding.ActivityMainBinding
import com.example.gmapdemo.utils.PrefManager
import com.google.firebase.auth.FirebaseAuth
import com.qamar.curvedbottomnaviagtion.CurvedBottomNavigation

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefManager: PrefManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Deleted setSupportActionBar and its related logic.

        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)

        // Initialize PrefManager
        prefManager = PrefManager.getInstance(this)

        val headerView: View = navView.getHeaderView(0)

        // Get the TextView and set the user's email.
        val textViewUserEmail: TextView = headerView.findViewById(R.id.tv_email)
        textViewUserEmail.text = prefManager.getUserEmail()

        // Get the TextView and set the userId
        val textViewUserId: TextView = headerView.findViewById(R.id.tv_userId)
        textViewUserId.text = FirebaseAuth.getInstance().currentUser?.uid ?: "Not logged in"

        // User not logged in, jump to the login page.
        if (FirebaseAuth.getInstance().currentUser == null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            finish()
        }

        val btnLogout: Button = headerView.findViewById(R.id.btn_logout)
        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            // Clear the user email saved in PrefManager
            prefManager.clear()
            // Jump back to the login page.
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }

        val bottomNavigation = findViewById<CurvedBottomNavigation>(R.id.bottomNavigation)
        bottomNavigation.add(CurvedBottomNavigation.Model(1, "Home", R.drawable.ic_home))
        bottomNavigation.add(CurvedBottomNavigation.Model(2, "Weather", R.drawable.ic_weather))
        bottomNavigation.add(CurvedBottomNavigation.Model(3, "Record", R.drawable.ic_record))
        bottomNavigation.add(CurvedBottomNavigation.Model(4, "Profile", R.drawable.ic_person))

        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.nav_home -> bottomNavigation.show(1)
                R.id.nav_weather -> bottomNavigation.show(2)
                R.id.nav_record -> bottomNavigation.show(3)
                R.id.nav_profile -> bottomNavigation.show(4)
            }
        }

        // Handle bottom navigation click event
        bottomNavigation.setOnClickMenuListener {
            when (it.id) {
                1 -> navController.navigate(R.id.nav_home)
                2 -> navController.navigate(R.id.nav_weather)
                3 -> navController.navigate(R.id.nav_record)
                4 -> navController.navigate(R.id.nav_profile)
            }
        }

        // Set default selected item
        bottomNavigation.show(1)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // [Deprecated] Inflate the menu; this adds items to the action bar if it is present.
      //  menuInflater.inflate(R.menu.main, menu)
        return true
    }
}
