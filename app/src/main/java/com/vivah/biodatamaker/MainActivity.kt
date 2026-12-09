package com.vivah.biodatamaker

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.vivah.biodatamaker.astrology.VedicKundliEngine
import com.vivah.biodatamaker.databinding.ActivityMainBinding
import com.vivah.biodatamaker.databinding.ItemDynamicFieldBinding
import com.vivah.biodatamaker.model.AppLanguage
import com.vivah.biodatamaker.model.BiodataState
import com.vivah.biodatamaker.model.BiodataTheme
import com.vivah.biodatamaker.model.CityDatabase
import com.vivah.biodatamaker.model.DynamicField
import com.vivah.biodatamaker.pdf.A4BiodataRenderer

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var state: BiodataState
    private var lastExportedPdfUri: Uri? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { loadSelectedPhoto(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initDefaultState()
        setupListeners()
        rebuildDynamicFieldViews()
        recalculateKundliAndRefresh()
    }

    private fun initDefaultState() {
        val defaultCity = CityDatabase.CITIES.first()
        val initialKundli = VedicKundliEngine.calculateKundli(1999, 5, 29, 20, 50, defaultCity)

        state = BiodataState(
            language = AppLanguage.MARATHI,
            theme = BiodataTheme.ROYAL_PURPLE_GOLD,
            sacredHeader = "|| श्री गणेशाय नमः ||",
            fullName = "चि. निलेश नंदकुमार",
            birthYear = 1999,
            birthMonth = 5,
            birthDay = 29,
            birthHour = 20,
            birthMinute = 50,
            birthCity = defaultCity,
            personalFields = mutableListOf(
                DynamicField(labelMr = "जात", labelEn = "Caste", value = "हिन्दू - पद्मशाली"),
                DynamicField(labelMr = "उंची", labelEn = "Height", value = "५ फूट ३ इंच"),
                DynamicField(labelMr = "शिक्षण", labelEn = "Education", value = "बी - कॉम"),
                DynamicField(labelMr = "नोकरी", labelEn = "Occupation", value = "सेल्स एक्झिक्युटिव्ह")
            ),
            familyFields = mutableListOf(
                DynamicField(labelMr = "वडिल", labelEn = "Father", value = "श्री. नंदकुमार"),
                DynamicField(labelMr = "आई", labelEn = "Mother", value = "सौ. सुनीता"),
                DynamicField(labelMr = "भाऊ", labelEn = "Brother", value = "१ विवाहित"),
                DynamicField(labelMr = "बहिण", labelEn = "Sister", value = "१ अविवाहित"),
                DynamicField(labelMr = "मामा", labelEn = "Maternal Uncle", value = "श्री. चंद्रय्या"),
                DynamicField(labelMr = "पत्ता", labelEn = "Address", value = "सोलापूर, महाराष्ट्र."),
                DynamicField(labelMr = "संपर्क", labelEn = "Contact", value = "+91 98XXXXXXXX")
            ),
            kundliData = initialKundli
        )

        // Setup City Dropdown
        val cityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            CityDatabase.CITIES
        )
        binding.actvBirthCity.setAdapter(cityAdapter)
        binding.actvBirthCity.setText(defaultCity.toString(), false)
    }

    private fun setupListeners() {
        // Language Toggle (Marathi / English)
        binding.toggleLanguage.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            state.language = if (checkedId == R.id.btnLangMarathi) {
                AppLanguage.MARATHI
            } else {
                AppLanguage.ENGLISH
            }
            updateDateTimeButtons()
            rebuildDynamicFieldViews()
            refreshPreview()
        }

        // Sacred Header
        binding.etSacredHeader.doAfterTextChanged {
            state.sacredHeader = it?.toString().orEmpty()
            refreshPreview()
        }

        // Full Name
        binding.etFullName.doAfterTextChanged {
            state.fullName = it?.toString().orEmpty()
            refreshPreview()
        }

        // Theme Chips
        binding.chipGroupTheme.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            state.theme = when (id) {
                R.id.chipThemeCrimson -> BiodataTheme.MARATHA_CRIMSON_GOLD
                R.id.chipThemeEmerald -> BiodataTheme.EMERALD_IVORY
                R.id.chipThemePeacock -> BiodataTheme.PEACOCK_TEAL
                else -> BiodataTheme.ROYAL_PURPLE_GOLD
            }
            refreshPreview()
        }

        // Photo Upload & 3.5 x 4.5 cm Zoom/Pan
        binding.btnSelectPhoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.sliderPhotoZoom.addOnChangeListener { _, value, _ ->
            state.photoZoom = value
            binding.ivPhotoThumb.scaleX = value
            binding.ivPhotoThumb.scaleY = value
            refreshPreview()
        }

        binding.sliderPhotoPanY.addOnChangeListener { _, value, _ ->
            state.photoPanY = value
            binding.ivPhotoThumb.translationY = value * 24f
            refreshPreview()
        }

        // Date of Birth Picker
        binding.btnPickDob.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, monthZero, dayOfMonth ->
                    state.birthYear = year
                    state.birthMonth = monthZero + 1
                    state.birthDay = dayOfMonth
                    updateDateTimeButtons()
                    recalculateKundliAndRefresh()
                },
                state.birthYear,
                state.birthMonth - 1,
                state.birthDay
            ).show()
        }

        // Birth Time Picker
        binding.btnPickTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, hourOfDay, minute ->
                    state.birthHour = hourOfDay
                    state.birthMinute = minute
                    updateDateTimeButtons()
                    recalculateKundliAndRefresh()
                },
                state.birthHour,
                state.birthMinute,
                false
            ).show()
        }

        // Birth City Selection
        binding.actvBirthCity.setOnItemClickListener { _, _, position, _ ->
            state.birthCity = CityDatabase.CITIES[position]
            recalculateKundliAndRefresh()
        }

        // Add Fields Buttons (Personal & Family)
        binding.btnAddPersonalField.setOnClickListener {
            showAddFieldDialog(isFamily = false)
        }
        binding.btnAddFamilyField.setOnClickListener {
            showAddFieldDialog(isFamily = true)
        }

        // Export A4 PDF Button
        binding.btnExportPdf.setOnClickListener {
            try {
                val (uri, fileName) = A4BiodataRenderer.exportToA4Pdf(this, state)
                lastExportedPdfUri = uri
                Toast.makeText(
                    this,
                    "A4 PDF Saved in Downloads: $fileName",
                    Toast.LENGTH_LONG
                ).show()
                openPdfViewer(uri)
            } catch (e: Exception) {
                Toast.makeText(this, "PDF Export Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        // Share PDF Button
        binding.btnSharePdf.setOnClickListener {
            val uri = lastExportedPdfUri ?: A4BiodataRenderer.exportToA4Pdf(this, state).first.also {
                lastExportedPdfUri = it
            }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share Biodata A4 PDF"))
        }
    }

    private fun showAddFieldDialog(isFamily: Boolean) {
        val presets = if (isFamily) {
            arrayOf(
                "आजोळ / Maternal Home",
                "चुलते / Paternal Uncle",
                "उत्पन्न / Family Income",
                "जमीन / Property",
                "अपेक्षा / Partner Expectations",
                "इतर माहिती / Custom Field"
            )
        } else {
            arrayOf(
                "गोत्र / Gotra",
                "रक्तगट / Blood Group",
                "वर्ण / Complexion",
                "वार्षिक उत्पन्न / Annual Income",
                "छंद / Hobbies",
                "इतर माहिती / Custom Field"
            )
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (isFamily) "कौटुंबिक माहिती जोडा / Add Family Field" else "वैयक्तिक माहिती जोडा / Add Personal Field")
            .setItems(presets) { _, which ->
                val chosen = presets[which]
                val parts = chosen.split("/")
                val mr = parts.getOrNull(0)?.trim().orEmpty()
                val en = parts.getOrNull(1)?.trim().orEmpty()

                val newField = if (which == presets.lastIndex) {
                    DynamicField(labelMr = "नवीन शीर्षक", labelEn = "Custom Label", value = "")
                } else {
                    DynamicField(labelMr = mr, labelEn = en, value = "")
                }

                if (isFamily) {
                    state.familyFields.add(newField)
                } else {
                    state.personalFields.add(newField)
                }
                rebuildDynamicFieldViews()
                refreshPreview()
            }
            .show()
    }

    private fun rebuildDynamicFieldViews() {
        binding.containerPersonalFields.removeAllViews()
        state.personalFields.forEach { field ->
            addFieldRow(binding.containerPersonalFields, state.personalFields, field)
        }

        binding.containerFamilyFields.removeAllViews()
        state.familyFields.forEach { field ->
            addFieldRow(binding.containerFamilyFields, state.familyFields, field)
        }
    }

    private fun addFieldRow(
        parent: android.widget.LinearLayout,
        list: MutableList<DynamicField>,
        field: DynamicField
    ) {
        val rowBinding = ItemDynamicFieldBinding.inflate(LayoutInflater.from(this), parent, false)
        rowBinding.etFieldLabel.setText(field.displayLabel(state.language))
        rowBinding.etFieldValue.setText(field.value)

        rowBinding.etFieldLabel.doAfterTextChanged {
            val txt = it?.toString().orEmpty()
            if (state.language == AppLanguage.MARATHI) {
                field.labelMr = txt
            } else {
                field.labelEn = txt
            }
            refreshPreview()
        }

        rowBinding.etFieldValue.doAfterTextChanged {
            field.value = it?.toString().orEmpty()
            refreshPreview()
        }

        rowBinding.btnRemoveField.setOnClickListener {
            list.remove(field)
            rebuildDynamicFieldViews()
            refreshPreview()
        }

        parent.addView(rowBinding.root)
    }

    private fun loadSelectedPhoto(uri: Uri) {
        contentResolver.openInputStream(uri)?.use { stream ->
            val bitmap = BitmapFactory.decodeStream(stream)
            if (bitmap != null) {
                state.photoBitmap = bitmap
                binding.ivPhotoThumb.setImageBitmap(bitmap)
                refreshPreview()
            }
        }
    }

    private fun updateDateTimeButtons() {
        val dob = String.format("%02d/%02d/%04d", state.birthDay, state.birthMonth, state.birthYear)
        val time = String.format("%02d:%02d", state.birthHour, state.birthMinute)
        if (state.language == AppLanguage.MARATHI) {
            binding.btnPickDob.text = "जन्म तारीख: $dob"
            binding.btnPickTime.text = "जन्म वेळ: $time"
        } else {
            binding.btnPickDob.text = "DOB: $dob"
            binding.btnPickTime.text = "Time: $time"
        }
    }

    private fun recalculateKundliAndRefresh() {
        state.kundliData = VedicKundliEngine.calculateKundli(
            year = state.birthYear,
            month = state.birthMonth,
            day = state.birthDay,
            hour = state.birthHour,
            minute = state.birthMinute,
            city = state.birthCity
        )
        val k = state.kundliData
        binding.tvKundliSummaryBanner.text =
            "राशी: ${k.rashiMr} (${k.rashiEn}) • नक्षत्र: ${k.nakshatraMr} • जन्म अक्षर: ${k.janmaAkshar} • गण: ${k.ganMr}"
        refreshPreview()
    }

    private fun refreshPreview() {
        binding.biodataPreviewView.state = state
    }

    private fun openPdfViewer(uri: Uri) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (viewIntent.resolveActivity(packageManager) != null) {
            startActivity(viewIntent)
        }
    }
}
