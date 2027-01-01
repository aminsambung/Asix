package com.aminsambung.asic

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.aminsambung.asic.ui.RotaryKnobView

class EqualizerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_equalizer)

        findViewById<ImageView>(R.id.btnBackEq).setOnClickListener { finish() }
        val sbIds = listOf(R.id.sbBand0, R.id.sbBand1, R.id.sbBand2, R.id.sbBand3, R.id.sbBand4)
        val tvIds = listOf(R.id.tvBand0, R.id.tvBand1, R.id.tvBand2, R.id.tvBand3, R.id.tvBand4)

        val presets = mapOf(
            "Custom" to listOf(18, 15, 15, 21, 14),
            "Normal" to listOf(15, 15, 15, 15, 15),
            "Rock" to listOf(20, 17, 13, 18, 21),
            "Pop" to listOf(13, 18, 20, 18, 13),
            "Jazz" to listOf(18, 16, 14, 17, 19),
            "Bass Boost" to listOf(25, 20, 15, 14, 14)
        )
        val names = presets.keys.toList()
        val spinner = findViewById<Spinner>(R.id.spinnerPreset)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                presets[names[pos]]?.forEachIndexed { i, prog ->
                    findViewById<SeekBar>(sbIds[i]).progress = prog
                    findViewById<TextView>(tvIds[i]).text = (prog - 15).toString()
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        sbIds.forEachIndexed { i, sbId ->
            val tv = findViewById<TextView>(tvIds[i])
            findViewById<SeekBar>(sbId).setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { tv.text = (p - 15).toString() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }

        findViewById<ImageView>(R.id.btnMoreEq).setOnClickListener { v ->
            val pm = PopupMenu(this, v)
            pm.menu.add("Reset ke Flat")
            pm.setOnMenuItemClickListener {
                spinner.setSelection(1)
                Toast.makeText(this, "Ekualiser direset", Toast.LENGTH_SHORT).show()
                true
            }
            pm.show()
        }

        findViewById<RotaryKnobView>(R.id.knobBass).value = 0.25f
        findViewById<RotaryKnobView>(R.id.knobVirt).value = 0.20f
    }
}
