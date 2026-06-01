package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.viewmodel.RatiblyViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("رتبلي اونلاين", appName)
  }

  @Test
  fun `instantiate ViewModel and check initial state`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = RatiblyViewModel(app)
    assertNotNull(viewModel.uiState.value)
    assertEquals(3, viewModel.uiState.value.tasks.size)
  }
}
