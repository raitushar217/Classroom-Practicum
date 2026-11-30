package com.example.reater.ui.fragments.authentication

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.reater.R
import com.example.reater.databinding.FragmentSigninBinding
import com.example.reater.models.LoginRequest
import com.example.reater.models.UserDto
import com.example.reater.teacherapp.TeacherMainActivity
import com.example.reater.ui.activities.MainActivity
import com.example.reater.utils.NetworkResult
import com.example.reater.utils.TokenManager
import com.example.reater.viewmodels.AuthenticationViewModel
import com.google.android.material.tabs.TabLayout
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SigninFragment : Fragment() {
    private var _binding:FragmentSigninBinding?=null
    private val binding get() = _binding!!
    private lateinit var authenticationViewModel: AuthenticationViewModel
    private var isStudentTab = true
    private var awaitingLogin = false

    @Inject
    lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?){
        super.onCreate(savedInstanceState)
        authenticationViewModel= ViewModelProvider(requireActivity())[AuthenticationViewModel::class.java]
    }
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding= FragmentSigninBinding.inflate(inflater, container, false)
        binding.progressBar.visibility = View.INVISIBLE

        binding.roleTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = applyRole(isStudent = tab.position == 0)
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
        applyRole(isStudent = binding.roleTabs.selectedTabPosition != 1)

        binding.signInButton.setOnClickListener { doLogin() }
        binding.createAccountLink.setOnClickListener {
            findNavController().navigate(R.id.action_signinFragment_to_signUpFragment)
        }
        binding.adminPortalLink.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://iiituna-backend.onrender.com/admin")))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(requireContext(), "No browser found to open the admin portal", Toast.LENGTH_SHORT).show()
            }
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        authenticationViewModel.StudentProfileResponse.observe(viewLifecycleOwner) { response ->
            handleLoginResult(response, response.data?.token, response.data?.user)
        }
        authenticationViewModel.TeacherProfileResponse.observe(viewLifecycleOwner) { response ->
            handleLoginResult(response, response.data?.token, response.data?.user)
        }
    }

    private fun applyRole(isStudent: Boolean) {
        isStudentTab = isStudent
        binding.identifierLabel.text = if (isStudent) "Enrollment Number" else "Faculty ID"
        binding.emailEditText.hint = if (isStudent) "e.g. 22114" else "e.g. T104"
        binding.signInButton.text = if (isStudent) "Sign In as Student" else "Sign In as Faculty"
        binding.createAccountRow.visibility = if (isStudent) View.VISIBLE else View.GONE
    }

    private fun doLogin() {
        val id = binding.emailEditText.text.toString().trim()
        val password = binding.passwordEditText.text.toString().trim()
        if (id.isEmpty() || password.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill in all fields.", Toast.LENGTH_SHORT).show()
            return
        }
        awaitingLogin = true
        val request = LoginRequest(id, password)
        if (isStudentTab) authenticationViewModel.getStudentProfile(request)
        else authenticationViewModel.getTeacherProfile(request)
    }

    private fun handleLoginResult(response: NetworkResult<*>, token: String?, user: UserDto?) {
        if (!awaitingLogin) return
        when (response) {
            is NetworkResult.Loading -> {
                binding.progressBar.visibility = View.VISIBLE
                binding.signInButton.isEnabled = false
            }

            is NetworkResult.Error -> {
                awaitingLogin = false
                binding.progressBar.visibility = View.INVISIBLE
                binding.signInButton.isEnabled = true
                Toast.makeText(requireContext(), response.message ?: "Error Connecting to Server", Toast.LENGTH_SHORT).show()
            }

            is NetworkResult.Success -> {
                awaitingLogin = false
                binding.progressBar.visibility = View.INVISIBLE
                binding.signInButton.isEnabled = true
                if (token == null || user == null) {
                    Toast.makeText(requireContext(), "Error Connecting to Server", Toast.LENGTH_SHORT).show()
                    return
                }
                val expectedRole = if (isStudentTab) "student" else "teacher"
                if (!user.role.equals(expectedRole, ignoreCase = true)) {
                    val message = if (isStudentTab) "This is a faculty ID. Use the Faculty tab."
                    else "This is a student ID. Use the Student tab."
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                    return
                }
                tokenManager.saveToken(token)
                if (isStudentTab) {
                    tokenManager.saveUserInfo(user.identificationNumber, user.name ?: "")
                    tokenManager.saveStudentProfile(user)
                } else {
                    tokenManager.saveUserInfo(user.identificationNumber, user.name ?: "Teacher")
                }
                Toast.makeText(requireContext(), "Successfully Logged In", Toast.LENGTH_SHORT).show()
                val target = if (isStudentTab) MainActivity::class.java else TeacherMainActivity::class.java
                startActivity(Intent(requireContext(), target))
                requireActivity().finish()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
