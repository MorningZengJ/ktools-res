package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.usecase.HolidayUseCase
import com.morningzeng.ktools.service.usecase.TagUseCase
import com.morningzeng.ktools.service.repository.PreferencesRepository
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HolidayDetailViewModelTest {

    @MockK
    private lateinit var application: Application

    @MockK
    private lateinit var holidayRepository: HolidayRepository

    @MockK
    private lateinit var tagRepository: TagRepository

    @MockK
    private lateinit var calendarService: CalendarService

    @MockK
    private lateinit var holidayUseCase: HolidayUseCase

    @MockK
    private lateinit var tagUseCase: TagUseCase

    @MockK(relaxed = true)
    private lateinit var savedStateHandle: androidx.lifecycle.SavedStateHandle

    @MockK
    private lateinit var preferencesRepository: PreferencesRepository

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        // Mock android.util.Log to avoid "not mocked" errors in unit tests
        mockkStatic(Log::class)
        every { Log.e(any<String>(), any<String>(), any<Throwable>()) } returns 0
        every { Log.d(any<String>(), any<String>()) } returns 0
        every { Log.i(any<String>(), any<String>()) } returns 0
        every { Log.w(any<String>(), any<String>(), any<Throwable>()) } returns 0
    }

    @Test
    fun `init with holidayId greater than 0 calls loadHolidayDetail`() = runTest(testDispatcher) {
        every { savedStateHandle.get<Long>("holidayId") } returns 1L

        coEvery { holidayUseCase.getHoliday(eq(1L), any()) } returns null

        val vm = createViewModel()

        // Verify getHoliday was called (which happens inside loadHolidayDetail)
        coVerify { holidayUseCase.getHoliday(eq(1L), any()) }
    }

    @Test
    fun `init with holidayId less than 0 does not call loadHolidayDetail`() = runTest(testDispatcher) {
        every { savedStateHandle.get<Long>("holidayId") } returns -1L

        val vm = createViewModel()

        // Verify getHoliday was NOT called for virtual holiday
        coVerify(exactly = 0) { holidayUseCase.getHoliday(-1L, any()) }
        coVerify(exactly = 0) { holidayUseCase.getHoliday(any(), any()) }
    }

    @Test
    fun `loadVirtualHoliday with valid params creates Holiday with current year`() = runTest(testDispatcher) {
        every { savedStateHandle.get<Long>("holidayId") } returns -1001L

        val vm = createViewModel()

        // RepeatType.YEARLY = 0, RepeatType.MONTHLY = 1
        val params = mapOf(
            "title" to "立春",
            "calendarType" to "0",
            "month" to "2",
            "day" to "4",
            "repeatType" to "0"
        )

        vm.loadVirtualHoliday(params)

        val holiday = vm.holiday.value
        assertNotNull(holiday)
        assertEquals("立春", holiday!!.title)
        assertEquals(-1001L, holiday.id)
        assertEquals(CalendarType.LUNAR, holiday.calendarType)
        assertEquals(2, holiday.month)
        assertEquals(4, holiday.day)
        assertEquals(RepeatType.YEARLY, holiday.repeatType)
        // year should be set to current year
        assertEquals(LocalDate.now().year, holiday.year)
    }

    @Test
    fun `loadVirtualHoliday with invalid params sets holiday to null`() = runTest(testDispatcher) {
        every { savedStateHandle.get<Long>("holidayId") } returns -1001L

        val vm = createViewModel()

        // Missing title
        val params = mapOf(
            "calendarType" to "0",
            "month" to "2",
            "day" to "4",
            "repeatType" to "0"
        )

        vm.loadVirtualHoliday(params)

        assertNull(vm.holiday.value)
        assertTrue(vm.holidayTags.value.isEmpty())
    }

    private fun createViewModel(): HolidayDetailViewModel {
        return HolidayDetailViewModel(
            application = application,
            holidayRepository = holidayRepository,
            tagRepository = tagRepository,
            calendarService = calendarService,
            holidayUseCase = holidayUseCase,
            tagUseCase = tagUseCase,
            savedStateHandle = savedStateHandle,
            preferencesRepository = preferencesRepository
        )
    }
}
