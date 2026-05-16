package com.example.gmapdemo

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.gmapdemo.utils.PrefManager
import androidx.fragment.app.Fragment
import com.example.gmapdemo.ui.home.HomeFragment
import com.example.gmapdemo.ui.profile.UserProfileFragment
import com.example.gmapdemo.ui.record.RecordFragment
import com.example.gmapdemo.ui.weather.WeatherFragment
import com.google.firebase.auth.FirebaseAuth
import com.qamar.curvedbottomnaviagtion.CurvedBottomNavigation


class MainActivity3 : AppCompatActivity() {

    //private lateinit var binding: ActivityMainBinding
    private lateinit var prefManager: PrefManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(R.layout.activity_main4)

        // If User not logged in, jump to the login page.
        if (FirebaseAuth.getInstance().currentUser == null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Initialize toolbar
        //setSupportActionBar(binding.appBarMain.toolbar)

        // Initialize PrefManager
        //prefManager = PrefManager.getInstance(this)
//
        //// Display user information
        //val textViewUserEmail: TextView = findViewById(R.id.tv_email)
        //textViewUserEmail.text = prefManager.getUserEmail()
//
        //val textViewUserId: TextView = findViewById(R.id.tv_userId)
        //textViewUserId.text = FirebaseAuth.getInstance().currentUser?.uid ?: "Not logged in"
//
        //val btnLogout: Button = findViewById(R.id.btn_logout)
        //btnLogout.setOnClickListener {
        //    FirebaseAuth.getInstance().signOut()
        //    prefManager.clear()
        //    val intent = Intent(this, LoginActivity::class.java)
        //    startActivity(intent)
        //    finish()
        //}
//
        // Set the bottom navigation bar
        val bottomNavigation = findViewById<CurvedBottomNavigation>(R.id.bottomNavigation)
        bottomNavigation.add(
            CurvedBottomNavigation.Model(1, "Home", R.drawable.ic_home)
        )
        bottomNavigation.add(
            CurvedBottomNavigation.Model(2, "Weather", R.drawable.ic_weather)
        )
        bottomNavigation.add(
            CurvedBottomNavigation.Model(3, "Record", R.drawable.ic_record)
        )
        bottomNavigation.add(
            CurvedBottomNavigation.Model(4, "Profile", R.drawable.ic_person)
        )

        // Bottom navigation bar click listener
        bottomNavigation.setOnClickMenuListener {
            when (it.id) {
                1 -> replaceFragment(HomeFragment())
                2 -> replaceFragment(WeatherFragment())
                3 -> replaceFragment(RecordFragment())
                4 -> replaceFragment(UserProfileFragment())
            }
        }

        // Default display HomeFragment
        replaceFragment(HomeFragment())
        bottomNavigation.show(1)
    }

    // Fragment Replacement Method
    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }


}
