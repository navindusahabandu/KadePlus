package com.example.kadepluse

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText

class CustomerHomeFragment : Fragment() {
    private val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

    private lateinit var btnAllTowns: MaterialButton
    private lateinit var btnMatara: MaterialButton
    private lateinit var btnWeligama: MaterialButton
    private lateinit var btnMirissa: MaterialButton
    private lateinit var btnDikwella: MaterialButton
    private lateinit var btnAkuressa: MaterialButton
    private lateinit var restaurantContainer: LinearLayout
    private lateinit var searchEditText: TextInputEditText

    // Filter buttons list for easy management
    private lateinit var filterButtons: List<MaterialButton>
    private val townNames = listOf("All", "Matara", "Weligama", "Mirissa", "Dikwella", "Akuressa")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_customer_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initializeViews(view)
        setupFilterButtons()
        setupSearchFunctionality()
        setupRestaurantCards()
    }

    private fun initializeViews(view: View) {
        btnAllTowns = view.findViewById(R.id.btn_all_towns)
        btnMatara = view.findViewById(R.id.btn_matara)
        btnWeligama = view.findViewById(R.id.btn_weligama)
        btnMirissa = view.findViewById(R.id.btn_mirissa)
        btnDikwella = view.findViewById(R.id.btn_dikwella)
        btnAkuressa = view.findViewById(R.id.btn_akuressa)
        restaurantContainer = view.findViewById(R.id.restaurant_container)
        searchEditText = view.findViewById(R.id.et_search)

        filterButtons = listOf(btnAllTowns, btnMatara, btnWeligama, btnMirissa, btnDikwella, btnAkuressa)
    }

    private fun setupFilterButtons() {
        filterButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                selectFilterButton(button)
                filterRestaurantsByTown(townNames[index])
            }
        }
    }

    private fun selectFilterButton(selectedButton: MaterialButton) {
        // Reset all buttons to white bg and orange text
        filterButtons.forEach { button ->
            button.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.white)
            button.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_orange))
            button.strokeColor = ContextCompat.getColorStateList(requireContext(), R.color.brand_orange)
        }

        // Set selected button to orange bg and white text
        selectedButton.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.brand_orange)
        selectedButton.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        selectedButton.strokeColor = ContextCompat.getColorStateList(requireContext(), R.color.brand_orange)
    }

    private fun filterRestaurantsByTown(town: String) {
        // Filter restaurant cards based on businessAddress, case-insensitive
        for (i in 0 until restaurantContainer.childCount) {
            val card = restaurantContainer.getChildAt(i)
            val cardData = card.tag as? RestaurantData
            when (town) {
                "All" -> card.visibility = View.VISIBLE
                else -> {
                    if (cardData?.businessAddress?.equals(town, ignoreCase = true) == true) {
                        card.visibility = View.VISIBLE
                    } else {
                        card.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun setupSearchFunctionality() {
        // Change search bar text color to black and increase height
        searchEditText.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
        val params = searchEditText.layoutParams
        params.height = (params.height * 1.8).toInt() // Increase height by 30%
        searchEditText.layoutParams = params

        // Implement search functionality
        searchEditText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterRestaurantsBySearch(s.toString())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun filterRestaurantsBySearch(query: String) {
        val searchText = query.trim()
        for (i in 0 until restaurantContainer.childCount) {
            val card = restaurantContainer.getChildAt(i)
            val cardData = card.tag as? RestaurantData
            if (searchText.isEmpty() || cardData == null) {
                card.visibility = View.VISIBLE
            } else {
                // Match against businessAddress and description, case-insensitive
                if (cardData.businessAddress.contains(searchText, ignoreCase = true) ||
                    cardData.description.contains(searchText, ignoreCase = true)) {
                    card.visibility = View.VISIBLE
                } else {
                    card.visibility = View.GONE
                }
            }
        }
    }

    private fun setupRestaurantCards() {
        // Fetch all business owners from Firestore and display as restaurants
        db.collection("business_owners")
            .get()
            .addOnSuccessListener { documents ->
                restaurantContainer.removeAllViews()
                for (document in documents) {
                    val businessAddress = document.getString("businessAddress") ?: "Business Address"
                    val description = document.getString("description") ?: ""
                    val rating = document.getString("rating") ?: "4.5"
                    val deliveryTime = document.getString("deliveryTime") ?: "25-30 min"
                    val ownerId = document.id
                    val restaurant = RestaurantData(
                        businessAddress = businessAddress,
                        description = description,
                        rating = rating,
                        deliveryTime = deliveryTime,
                        ownerId = ownerId
                    )
                    createRestaurantCard(restaurant)
                }
            }
            .addOnFailureListener {
                // Optionally show a message or fallback UI
            }
    }

    private fun createRestaurantCard(restaurant: RestaurantData) {
        val card = MaterialCardView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 32)
            }
            radius = 32f
            cardElevation = 8f
            setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.white))
            tag = restaurant // Store restaurant data in tag for filtering
        }

        val cardContent = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        // Restaurant image
        val imageView = ImageView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                400
            ).apply {
                bottomMargin = 32
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_orange))
            setImageResource(R.drawable.restlogo)
        }

        // Restaurant details layout
        val detailsLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val textLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val nameText = android.widget.TextView(requireContext()).apply {
            text = restaurant.businessAddress
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }

        val ratingLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val ratingText = android.widget.TextView(requireContext()).apply {
            text = "⭐ ${restaurant.rating}"
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_orange))
        }

        val timeText = android.widget.TextView(requireContext()).apply {
            text = " • ${restaurant.deliveryTime}"
            textSize = 12f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = 24
            }
        }

        val viewMenuButton = MaterialButton(requireContext()).apply {
            text = "View Menu"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                140
            ).apply {
                leftMargin = 32
            }
            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_orange))
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setOnClickListener {
                openRestaurantMenu(restaurant)
            }
        }

        ratingLayout.addView(ratingText)
        ratingLayout.addView(timeText)
        
        textLayout.addView(nameText)
        textLayout.addView(ratingLayout)
        
        detailsLayout.addView(textLayout)
        detailsLayout.addView(viewMenuButton)

        cardContent.addView(imageView)
        cardContent.addView(detailsLayout)
        card.addView(cardContent)
        restaurantContainer.addView(card)
    }

    private fun openRestaurantMenu(restaurant: RestaurantData) {
        val intent = Intent(requireContext(), RestaurantMenuActivity::class.java).apply {
            putExtra("restaurant_name", restaurant.businessAddress)
            putExtra("restaurant_description", restaurant.description)
            putExtra("restaurant_rating", "⭐ ${restaurant.rating} • ${restaurant.deliveryTime}")
            putExtra("business_owner_id", restaurant.ownerId)
        }
        startActivity(intent)
    }

    // Data class to hold restaurant information
    data class RestaurantData(
        val businessAddress: String,
        val description: String,
        val rating: String,
        val deliveryTime: String,
        val ownerId: String
    )
}
