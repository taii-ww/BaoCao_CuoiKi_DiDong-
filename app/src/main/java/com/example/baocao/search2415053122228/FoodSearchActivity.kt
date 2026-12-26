package com.example.baocao.search2415053122228

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.baocao.R

class FoodSearchActivity : AppCompatActivity() {

    private lateinit var etSearch: EditText
    private lateinit var spCategory: Spinner
    private lateinit var btnClearFilter: Button
    private lateinit var tvResultCount: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var llFoodContainer: LinearLayout

    private val allFoods: List<FoodItem> = FoodSearchHelper.sampleFoods
    private val categories: List<String> = FoodSearchHelper.getCategories(allFoods)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_food_search_2415053122228)

        val root = findViewById<View>(R.id.searchRoot2415053122228)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + dpToPx(16),
                systemBars.top + dpToPx(16),
                systemBars.right + dpToPx(16),
                systemBars.bottom + dpToPx(16)
            )
            insets
        }

        etSearch = findViewById(R.id.etSearch2415053122228)
        spCategory = findViewById(R.id.spCategory2415053122228)
        btnClearFilter = findViewById(R.id.btnClearFilter2415053122228)
        tvResultCount = findViewById(R.id.tvResultCount2415053122228)
        tvEmpty = findViewById(R.id.tvEmpty2415053122228)
        llFoodContainer = findViewById(R.id.llFoodContainer2415053122228)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spCategory.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                applyFilter()
            }
        })

        spCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                applyFilter()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                applyFilter()
            }
        }

        btnClearFilter.setOnClickListener {
            etSearch.setText("")
            spCategory.setSelection(0)
            applyFilter()
        }

        applyFilter()
    }

    private fun applyFilter() {
        val query = etSearch.text?.toString().orEmpty()
        val selectedCategory = spCategory.selectedItem?.toString() ?: FoodSearchHelper.ALL_CATEGORY
        val filtered = FoodSearchHelper.filterFoods(allFoods, query, selectedCategory)

        tvResultCount.text = "Kết quả: ${filtered.size} / ${allFoods.size} thực phẩm"
        llFoodContainer.removeAllViews()

        if (filtered.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            return
        }

        tvEmpty.visibility = View.GONE
        val inflater = LayoutInflater.from(this)
        for (item in filtered) {
            val itemView = inflater.inflate(R.layout.item_food_2415053122228, llFoodContainer, false)
            val tvName = itemView.findViewById<TextView>(R.id.tvFoodName2415053122228)
            val tvMeta = itemView.findViewById<TextView>(R.id.tvFoodMeta2415053122228)
            val tvStatus = itemView.findViewById<TextView>(R.id.tvFoodStatus2415053122228)

            tvName.text = item.name
            tvMeta.text = "${item.category} | SL: ${item.quantity} | HSD: ${item.expiryDate}"
            tvStatus.text = item.status
            tvStatus.setTextColor(resolveStatusColor(item.status))

            llFoodContainer.addView(itemView)
        }
    }

    private fun resolveStatusColor(status: String): Int {
        return when (status) {
            FoodSearchHelper.STATUS_AVAILABLE -> Color.parseColor("#2E7D32")
            FoodSearchHelper.STATUS_USED -> Color.parseColor("#616161")
            FoodSearchHelper.STATUS_EXPIRED -> Color.parseColor("#D84315")
            else -> Color.parseColor("#334E68")
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
