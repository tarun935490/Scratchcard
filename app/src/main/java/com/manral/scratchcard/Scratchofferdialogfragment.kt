package com.manral.scratchcard

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.manral.scratchcard.databinding.DialogscratchofferBinding


class ScratchOfferDialogFragment : DialogFragment() {
    lateinit var binding: DialogscratchofferBinding
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogscratchofferBinding.inflate(layoutInflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val scratchView = view.findViewById<ScratchView>(R.id.scratchView)
        val btnClose = view.findViewById<View>(R.id.btnClose)
        val btnClaimOffer = view.findViewById<View>(R.id.btnClaimOffer)
        val tvTermsLink = view.findViewById<View>(R.id.tvTermsLink)

        scratchView.scratchThreshold = 0.5f
        scratchView.foilIconRes = R.drawable.scratchimg
        scratchView.onRevealListener = {
        }

        btnClose.setOnClickListener { dismiss() }

        btnClaimOffer.setOnClickListener {
            Toast.makeText(requireContext(), "Offer claimed!", Toast.LENGTH_SHORT).show()
        }

        tvTermsLink.setOnClickListener {
            showTermsSheet()
        }
    }

    private fun showTermsSheet() {
        val sheet = BottomSheetDialog(requireContext())
        sheet.setContentView(R.layout.bottomsheetterms)
        sheet.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        sheet.show()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        return dialog
    }
}